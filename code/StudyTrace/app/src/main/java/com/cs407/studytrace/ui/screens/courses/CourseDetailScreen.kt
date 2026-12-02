package com.cs407.studytrace.ui.screens.courses

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.cs407.studytrace.Helpers.CourseTotals
import com.cs407.studytrace.R
import com.cs407.studytrace.data.model.Course
import com.cs407.studytrace.data.model.Session
import com.cs407.studytrace.data.viewModel.CourseState
import com.cs407.studytrace.data.viewModel.CourseViewModel
import com.cs407.studytrace.data.viewModel.SessionViewModel
import com.cs407.studytrace.ui.components.EmptyState
import com.cs407.studytrace.ui.components.ErrorMessage
import com.cs407.studytrace.ui.components.LoadingIndicator
import com.cs407.studytrace.ui.components.PlaceholderScaffold
import com.cs407.studytrace.ui.screens.home.DeadlineRow
import com.cs407.studytrace.ui.screens.session.formatClock
import com.cs407.studytrace.ui.screens.session.formatSessionDate
import com.cs407.studytrace.ui.screens.session.formatStudyTime

/**
 * Page for one course, pushed on top of the Courses tab: totals, a button to start a session,
 * upcoming Canvas assignments and exams (when linked), and the course's past sessions.
 */
@Composable
fun CourseDetailScreen(
    courseId: String,
    onBack: () -> Unit,
    onStartSession: (courseId: String) -> Unit,
    courseViewModel: CourseViewModel = viewModel(),
    sessionViewModel: SessionViewModel = viewModel(),
) {
    // The course itself, from the shared CourseViewModel
    val courseState by courseViewModel.uiState.collectAsStateWithLifecycle()
    val message by courseViewModel.message.collectAsStateWithLifecycle()
    val course = courseState.courseById(courseId)
    // This course's past sessions from SessionViewModel
    val uiState by sessionViewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var showEditDialog by rememberSaveable { mutableStateOf(false) }
    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }

    // Reload every time this screen comes back into view, e.g. right after a session is saved
    LifecycleStartEffect(courseId) {
        sessionViewModel.loadSessions(courseId)
        onStopOrDispose { }
    }

    CourseMessageEffect(message, snackbarHostState, onShown = courseViewModel::messageShown)

    PlaceholderScaffold(
        title = course?.courseName ?: stringResource(R.string.course_fallback_title),
        onBack = onBack,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        actions = {
            // Edit and delete, once the course has loaded
            if (course != null) {
                IconButton(onClick = { showEditDialog = true }) {
                    Icon(Icons.Outlined.Edit, contentDescription = stringResource(R.string.course_edit_action))
                }
                IconButton(onClick = { showDeleteDialog = true }) {
                    Icon(Icons.Outlined.Delete, contentDescription = stringResource(R.string.course_delete_action))
                }
            }
        },
    ) {
        when {
            courseState.isLoading -> LoadingIndicator(message = stringResource(R.string.course_loading))
            courseState.loadFailed && course == null -> ErrorMessage(
                message = stringResource(R.string.courses_load_error),
                onRetry = courseViewModel::retry,
            )
            // Deleted (maybe on another phone) or never existed
            course == null -> EmptyState(
                icon = Icons.Outlined.School,
                title = stringResource(R.string.course_not_found_title),
                message = stringResource(R.string.course_not_found),
                actionLabel = stringResource(R.string.course_go_back),
                onAction = onBack,
            )
            else -> CourseContent(
                course = course,
                courseState = courseState,
                sessions = uiState.sessions,
                sessionsLoading = uiState.isLoading,
                sessionsError = uiState.error != null,
                onRetrySessions = { sessionViewModel.loadSessions(courseId) },
                onStartSession = { onStartSession(courseId) },
                onLinkCanvas = { showEditDialog = true },
            )
        }
    }

    // Edit and delete dialogs
    if (showEditDialog && course != null) {
        CourseEditorDialog(
            course = course,
            existingCourses = courseState.courses,
            canvasLabels = courseState.canvasLabels,
            onSave = { name, title, color, canvasLabel ->
                courseViewModel.updateCourse(course, name, title, color, canvasLabel)
                showEditDialog = false
            },
            onDismiss = { showEditDialog = false },
        )
    }
    if (showDeleteDialog && course != null) {
        DeleteCourseDialog(
            course = course,
            sessionCount = courseState.totals[course.courseId]?.sessionCount ?: 0,
            onConfirm = {
                showDeleteDialog = false
                courseViewModel.deleteCourse(course)
                // The page has nothing left to show, so go back to the Courses list
                onBack()
            },
            onDismiss = { showDeleteDialog = false },
        )
    }
}

/** Everything on the page once the course has loaded. */
@Composable
private fun CourseContent(
    course: Course,
    courseState: CourseState,
    sessions: List<Session>,
    sessionsLoading: Boolean,
    sessionsError: Boolean,
    onRetrySessions: () -> Unit,
    onStartSession: () -> Unit,
    onLinkCanvas: () -> Unit,
) {
    val totals = courseState.totals[course.courseId] ?: CourseTotals()

    // Avatar with the full title (or the name if there's no title)
    Row(verticalAlignment = Alignment.CenterVertically) {
        CourseAvatar(course, size = 48.dp)
        Text(
            course.courseTitle.ifBlank { course.courseName },
            style = MaterialTheme.typography.headlineSmall,
            fontFamily = FontFamily.Serif,
            modifier = Modifier.padding(start = 12.dp)
                /* CITE: For the following Text composables, Gemini said accessibility
                 * requirements must be completed by adding modifier headings - Nick */
                .semantics { heading() }
        )
    }

    // Totals for this course
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        CourseStatTile(
            label = stringResource(R.string.course_total_studied),
            value = formatStudyTime(totals.seconds),
            modifier = Modifier.weight(1f),
        )
        CourseStatTile(
            label = stringResource(R.string.course_sessions_stat),
            value = totals.sessionCount.toString(),
            modifier = Modifier.weight(1f),
        )
    }

    // Start a session for this course
    Button(
        onClick = onStartSession,
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
    ) {
        Text(stringResource(R.string.course_start_session))
    }

    UpcomingSection(course, courseState, onLinkCanvas)

    Text(
        stringResource(R.string.course_past_sessions),
        style = MaterialTheme.typography.titleMedium,
        fontFamily = FontFamily.Serif,
        modifier = Modifier.semantics { heading() }
    )
    // Loading, error, empty, or the list of past sessions
    when {
        sessionsLoading -> LoadingIndicator(message = stringResource(R.string.course_sessions_loading))
        sessionsError -> ErrorMessage(
            message = stringResource(R.string.course_sessions_error),
            onRetry = onRetrySessions,
        )
        sessions.isEmpty() -> EmptyState(
            icon = Icons.Outlined.Timer,
            title = stringResource(R.string.course_no_sessions_title),
            message = stringResource(R.string.course_no_sessions),
            actionLabel = stringResource(R.string.course_start_session),
            onAction = onStartSession,
        )
        else -> sessions.forEach { session -> PastSessionRow(session) }
    }
}

/** Assignments and exams from the linked Canvas course, or a hint on how to link one. */
@Composable
private fun UpcomingSection(course: Course, courseState: CourseState, onLinkCanvas: () -> Unit) {
    Text(
        stringResource(R.string.course_upcoming),
        style = MaterialTheme.typography.titleMedium,
        fontFamily = FontFamily.Serif,
        modifier = Modifier.semantics { heading() }
    )
    val deadlines = courseState.deadlinesByLabel[course.canvasLabel].orEmpty()
    when {
        // Canvas has synced, but this course isn't linked to one of its courses yet
        course.canvasLabel.isBlank() && courseState.canvasLabels.isNotEmpty() -> Column {
            Text(
                stringResource(R.string.course_link_canvas_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextButton(onClick = onLinkCanvas) {
                Text(stringResource(R.string.course_link_canvas_action))
            }
        }
        // Canvas isn't connected (or hasn't synced anything) yet
        course.canvasLabel.isBlank() -> Text(
            stringResource(R.string.course_connect_canvas_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        deadlines.isEmpty() -> Text(
            stringResource(R.string.course_nothing_due),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        else -> deadlines.forEach { deadline -> DeadlineRow(deadline) }
    }
}

/** One saved session, e.g. "Problem set 8" / "20:00 session · Nov 10, 2026, 2:15 PM". */
@Composable
private fun PastSessionRow(session: Session) {
    val defaultTitle = stringResource(R.string.session_default_title)
    val duration = formatClock(session.durationSeconds.toInt())
    // Sessions saved before T-10 have no start time, so leave the date off for those
    val summary = if (session.startedAtMillis > 0) {
        stringResource(R.string.session_row_summary, duration, formatSessionDate(session.startedAtMillis))
    } else {
        stringResource(R.string.session_row_summary_no_date, duration)
    }

    OutlinedCard(
        modifier = Modifier
            .fillMaxWidth()
            /* CITE: Gemini provided the mergeDescendants = true parameter to the semantics call for all
             * outlined cards in this screen. */
            // Allow Talkback to be enabled for users
            .semantics(mergeDescendants = true) { }
    ) {
        ListItem(
            headlineContent = { Text(session.title.ifBlank { defaultTitle }) },
            supportingContent = { Text(summary) },
            leadingContent = { Icon(Icons.Outlined.Timer, contentDescription = null) },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        )
    }
}
