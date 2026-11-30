package com.cs407.studytrace.data.viewModel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.cs407.studytrace.Helpers.CourseTotals
import com.cs407.studytrace.Helpers.UpcomingDeadline
import com.cs407.studytrace.Helpers.canvasCourseLabels
import com.cs407.studytrace.Helpers.cleanCourseName
import com.cs407.studytrace.Helpers.cleanCourseTitle
import com.cs407.studytrace.Helpers.courseDeadlines
import com.cs407.studytrace.Helpers.courseTotals
import com.cs407.studytrace.Helpers.isDuplicateCourseName
import com.cs407.studytrace.data.local.AppDatabase
import com.cs407.studytrace.data.model.Course
import com.cs407.studytrace.data.repository.CalenderRepository
import com.cs407.studytrace.data.repository.CourseRepository
import com.cs407.studytrace.data.repository.SessionRepository
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.ZoneId

/** One-time messages the Courses screens show in a snackbar. */
enum class CourseMessage { Added, Updated, Deleted, NotSaved, InvalidName, InvalidTitle, DuplicateName }

/** Everything the Courses hub, course pages and course pickers show. */
data class CourseState(
    // The user's courses, A to Z
    val courses: List<Course> = emptyList(),
    // Total time studied and number of sessions, by courseId
    val totals: Map<String, CourseTotals> = emptyMap(),
    // Course tags from the synced Canvas calendar, offered when linking a course to Canvas
    val canvasLabels: List<String> = emptyList(),
    // Upcoming Canvas assignments and exams, by linked Canvas tag
    val deadlinesByLabel: Map<String, List<UpcomingDeadline>> = emptyMap(),
    // Indicates whether the courses are being loaded or not
    val isLoading: Boolean = true,
    // True if the course list couldn't be loaded (the screen offers a retry)
    val loadFailed: Boolean = false,
) {
    fun courseById(courseId: String): Course? = courses.firstOrNull { it.courseId == courseId }
}

/**
 * State for the Courses hub (T-38): the signed-in user's courses from Firestore, with add, rename/recolor
 * and delete. One instance is shared by every screen in the main app (see StudyTraceApp), so Home,
 * Session prep and the recap all see the same list.
 */
class CourseViewModel(application: Application) : AndroidViewModel(application) {
    private val userId = FirebaseAuth.getInstance().currentUser?.uid.orEmpty()
    private val zone = ZoneId.systemDefault()
    // Where the course data comes from
    private val courseRepository = CourseRepository.create(application)
    private val sessionRepository =
        SessionRepository(AppDatabase.getDatabase(application).sessionDao(), application)
    private val calendarRepository = CalenderRepository.create(application)

    // retry() bumps this to listen to Firestore again after an error
    private val retryCount = MutableStateFlow(0)
    private val loadFailed = MutableStateFlow(false)

    private val _message = MutableStateFlow<CourseMessage?>(null)
    val message: StateFlow<CourseMessage?> = _message.asStateFlow()

    // The live course list. If Firestore fails, show an empty list and mark the load as failed.
    @OptIn(ExperimentalCoroutinesApi::class)
    private val courses: Flow<List<Course>> = retryCount.flatMapLatest {
        courseRepository.observeCourses(userId)
            .onStart { loadFailed.value = false }
            .catch {
                loadFailed.value = true
                emit(emptyList())
            }
    }

    // Rebuilt whenever courses, sessions or Canvas events change
    val uiState: StateFlow<CourseState> = if (userId.isBlank()) {
        MutableStateFlow(CourseState(isLoading = false))
    } else {
        combine(
            courses,
            sessionRepository.getUserSessions(userId),
            calendarRepository.observeEvents(userId),
            loadFailed,
        ) { courseList, sessions, events, failed ->
            val now = System.currentTimeMillis()
            // Only look up deadlines for Canvas tags that a course is linked to
            val linkedLabels = courseList.map { it.canvasLabel }.filter { it.isNotBlank() }.distinct()
            CourseState(
                courses = courseList,
                totals = courseTotals(sessions),
                canvasLabels = canvasCourseLabels(events),
                deadlinesByLabel = linkedLabels.associateWith { label -> courseDeadlines(events, label, now, zone) },
                isLoading = false,
                loadFailed = failed,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CourseState())
    }

    /** Checks the new course's fields, then saves it. */
    fun addCourse(nameText: String, titleText: String, color: Int, canvasLabel: String) {
        val name = cleanCourseName(nameText) ?: return showMessage(CourseMessage.InvalidName)
        val title = cleanCourseTitle(titleText) ?: return showMessage(CourseMessage.InvalidTitle)
        if (isDuplicateCourseName(name, uiState.value.courses)) return showMessage(CourseMessage.DuplicateName)
        if (userId.isBlank()) return

        save(CourseMessage.Added) {
            courseRepository.addCourse(userId, name, title, color, canvasLabel.trim())
        }
    }

    /** Checks the edited fields, then saves the course under the same id (its sessions stay attached). */
    fun updateCourse(course: Course, nameText: String, titleText: String, color: Int, canvasLabel: String) {
        val name = cleanCourseName(nameText) ?: return showMessage(CourseMessage.InvalidName)
        val title = cleanCourseTitle(titleText) ?: return showMessage(CourseMessage.InvalidTitle)
        if (isDuplicateCourseName(name, uiState.value.courses, exceptCourseId = course.courseId)) {
            return showMessage(CourseMessage.DuplicateName)
        }

        save(CourseMessage.Updated) {
            courseRepository.updateCourse(
                course.copy(courseName = name, courseTitle = title, color = color, canvasLabel = canvasLabel.trim())
            )
        }
    }

    /** Deletes the course and its sessions. */
    fun deleteCourse(course: Course) {
        save(CourseMessage.Deleted) { courseRepository.deleteCourse(course) }
    }

    /** Listens to Firestore again after the course list failed to load. */
    fun retry() {
        retryCount.value++
    }

    /** The screen calls this once it has shown the current message. */
    fun messageShown() {
        _message.value = null
    }

    // Runs a save, then reports whether it worked
    private fun save(success: CourseMessage, block: suspend () -> Unit) {
        viewModelScope.launch {
            _message.value = try {
                block()
                success
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                CourseMessage.NotSaved
            }
        }
    }

    private fun showMessage(message: CourseMessage) {
        _message.value = message
    }
}
