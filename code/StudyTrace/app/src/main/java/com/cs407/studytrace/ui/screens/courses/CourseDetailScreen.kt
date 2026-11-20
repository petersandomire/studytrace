package com.cs407.studytrace.ui.screens.courses

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.cs407.studytrace.R
import com.cs407.studytrace.data.model.Session
import com.cs407.studytrace.data.viewModel.SessionViewModel
import com.cs407.studytrace.ui.components.PlaceholderScaffold
import com.cs407.studytrace.ui.components.PlaceholderSection
import com.cs407.studytrace.ui.placeholderCourseById
import com.cs407.studytrace.ui.screens.session.formatClock
import com.cs407.studytrace.ui.screens.session.formatSessionDate

/** Detail screen for one course, pushed on top of the Courses tab. Lists that course's past sessions. */
@Composable
fun CourseDetailScreen(
    courseId: String,
    onBack: () -> Unit,
    onStartSession: (courseId: String) -> Unit,
    sessionViewModel: SessionViewModel = viewModel(),
) {
    val course = placeholderCourseById(courseId)
    // This course's past sessions from SessionViewModel
    val uiState by sessionViewModel.uiState.collectAsStateWithLifecycle()

    // Reload every time this screen comes back into view, e.g. right after a session is saved
    LifecycleStartEffect(courseId) {
        sessionViewModel.loadSessions(courseId)
        onStopOrDispose { }
    }

    PlaceholderScaffold(
        title = course?.code ?: stringResource(R.string.course_fallback_title),
        onBack = onBack,
    ) {
        Text(course?.title ?: courseId, style = MaterialTheme.typography.headlineSmall)

        // Start a session for this course
        Button(
            onClick = { onStartSession(courseId) },
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
        ) {
            Text(stringResource(R.string.course_start_session))
        }

        Text(
            stringResource(R.string.course_past_sessions),
            style = MaterialTheme.typography.titleMedium,
            fontFamily = FontFamily.Serif,
        )
        // Loading, error, empty, or the list of past sessions
        when {
            uiState.isLoading -> CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
            uiState.error != null -> Text(
                stringResource(R.string.course_sessions_error),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
            uiState.sessions.isEmpty() -> Text(
                stringResource(R.string.course_no_sessions),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            else -> uiState.sessions.forEach { session -> PastSessionRow(session) }
        }

        PlaceholderSection("Study plan")
        PlaceholderSection("Assignments + exams")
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

    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        ListItem(
            headlineContent = { Text(session.title.ifBlank { defaultTitle }) },
            supportingContent = { Text(summary) },
            leadingContent = { Icon(Icons.Outlined.Timer, contentDescription = null) },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        )
    }
}
