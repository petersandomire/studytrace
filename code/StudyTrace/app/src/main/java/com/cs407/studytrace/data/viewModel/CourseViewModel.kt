package com.cs407.studytrace.data.viewModel

import androidx.lifecycle.ViewModel
import com.cs407.studytrace.data.model.Course
import com.cs407.studytrace.data.model.StudyTraceData
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

// CITE: After I had tried implementing this class on my own, I asked Gemini for suggestions
// on how I could make it better, and what issues it has. I include all citations below.

data class CourseState(
    // A list of courses to be displayed
    val courses: List<Course> = emptyList(),
    // Indicates whether the courses are being loaded or not
    val isLoading: Boolean = false,
    // Stores error messages if any occur
    val error:String? = null
)

class CourseViewModel(private val dataRepository: StudyTraceData = StudyTraceData()) : ViewModel() {
    private val _uiState = MutableStateFlow(CourseState())

    val uiState = _uiState.asStateFlow()

    fun loadCourses(userId: String) {

        if (userId.isBlank()) {
            _uiState.value = _uiState.value.copy(error = "The userId was blank while being passed to loadCourses() in CourseViewModel!")
            return
        }
        // CITE: Gemini recommended using a try-catch block in case an exception occurs
        try {
            _uiState.value = _uiState.value.copy(isLoading = true)
            _uiState.value = _uiState.value.copy(error = null)

            dataRepository.getCourses(userId, onComplete =  { courseList ->
                _uiState.value = _uiState.value.copy(courses = courseList, isLoading = false)
            })
        } catch (e: Exception) {
            _uiState.value = _uiState.value.copy(error = e.message, isLoading = false)
        }
    }

    // CITE: I did not include courseId in this function call, because Gemini reminded me that FireStore
    // is responsible for generating it in the StudyTraceData class I previously implemented
    fun addCourse(userId: String, courseName: String, color: Int, ownerId: String) {
        // Check for valid parameters
        if (userId.isBlank()) {
            _uiState.value = _uiState.value.copy(error = "The userId was blank while being passed to addCourse() in CourseViewModel!")
            return
        }
        if (courseName.isBlank()) {
            _uiState.value = _uiState.value.copy(error = "The courseName was blank while being passed to addCourse() in CourseViewModel!")
            return
        }
        if (ownerId.isBlank()) {
            _uiState.value = _uiState.value.copy(error = "The ownerId was blank while being passed to addCourse() in CourseViewModel!")
            return
        }

        // Create a new course
        val newCourse = Course("", userId, courseName, color, ownerId)

        try {
            _uiState.value = _uiState.value.copy(isLoading = true)
            _uiState.value = _uiState.value.copy(error = null)

            dataRepository.addCourse(newCourse, onComplete = { course ->
                // CITE: Gemini helped me come up with this line to add the new course to the list of courses
                _uiState.value = _uiState.value.copy(courses = _uiState.value.courses + course, isLoading = false)
            })
        } catch (e: Exception) {
            _uiState.value = _uiState.value.copy(error = e.message, isLoading = false)
        }
    }

    fun deleteCourse(course: Course) {
        if (course == null) {
            _uiState.value = _uiState.value.copy(error = "The course was null while being passed to deleteCourse() in CourseViewModel!")
            return
        }

        try {
            _uiState.value = _uiState.value.copy(isLoading = true)
            _uiState.value = _uiState.value.copy(error = null)

            dataRepository.deleteCourse(course, onComplete = {
                // CITE: Gemini helped me come up with this line to remove the course from the list of courses
                _uiState.value = _uiState.value.copy(courses = _uiState.value.courses - course, isLoading = false)
            })
        } catch (e: Exception) {
            _uiState.value = _uiState.value.copy(error = e.message, isLoading = false)
        }
    }

    // CITE: Gemini recommended adding helper method to dismiss error messages
    fun clearError() {
        _uiState.value = _uiState.value.copy(error = null)
    }
}