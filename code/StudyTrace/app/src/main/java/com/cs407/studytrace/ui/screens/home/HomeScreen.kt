package com.cs407.studytrace.ui.screens.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Assignment
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.cs407.studytrace.R
import com.cs407.studytrace.Helpers.CourseStudyTime
import com.cs407.studytrace.data.viewModel.DashboardState
import com.cs407.studytrace.data.viewModel.DashboardViewModel
import com.cs407.studytrace.data.model.Session
import com.cs407.studytrace.Helpers.UpcomingDeadline
import com.cs407.studytrace.data.local.CalenderData.CalendarItemType
import com.cs407.studytrace.ui.components.EmptyState
import com.cs407.studytrace.ui.components.ErrorMessage
import com.cs407.studytrace.ui.components.LoadingIndicator
import com.cs407.studytrace.ui.components.GradientProgressRing
import com.cs407.studytrace.ui.components.PlaceholderScaffold
import com.cs407.studytrace.data.model.Course
import com.cs407.studytrace.ui.screens.courses.courseLabel
import com.cs407.studytrace.ui.screens.courses.displayColor
import com.cs407.studytrace.ui.screens.session.SessionHeader
import com.cs407.studytrace.ui.screens.session.SessionSectionLabel
import com.cs407.studytrace.ui.screens.session.formatClock
import com.cs407.studytrace.ui.screens.session.formatSessionDate
import com.cs407.studytrace.ui.screens.session.formatStudyTime
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/**
 * Home dashboard (#22), in the same order as the wireframe:
 * greeting → weekly study time and goal → start a session → assignments due → last session.
 */
@Composable
fun HomeScreen(
    onStartSession: (courseId: String?) -> Unit,
    onOpenProfile: () -> Unit,
    onOpenCourse: (courseId: String) -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenCourses: () -> Unit,
    onOpenRecap: () -> Unit,
    // The user's courses, from the shared CourseViewModel
    courses: List<Course>,
    coursesLoading: Boolean = false,
    coursesLoadFailed: Boolean = false,
    onRetryCourses: () -> Unit = {},
    viewModel: DashboardViewModel = viewModel(),
) {
    // Dashboard data from DashboardViewModel
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    // Course chosen in the start-session card. Falls back to the first course until one is picked,
    // or if the chosen course gets deleted.
    var pickedCourseId by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedCourseId = pickedCourseId?.takeIf { id -> courses.any { it.courseId == id } }
        ?: courses.firstOrNull()?.courseId

    // Recount "this week" and "due soon" every time Home comes back into view, e.g. after saving a session
    LifecycleStartEffect(Unit) {
        viewModel.refresh()
        onStopOrDispose { }
    }

    PlaceholderScaffold(
        title = stringResource(R.string.home_title),
        actions = {
            IconButton(onClick = onOpenProfile) {
                Icon(Icons.Outlined.AccountCircle, contentDescription = stringResource(R.string.home_open_profile))
            }
        },
    ) {
        // Greeting with today's date
        SessionHeader(
            eyebrow = LocalDate.now().format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL)),
            heading = if (state.firstName.isNotBlank()) {
                stringResource(R.string.home_greeting, state.firstName)
            } else {
                stringResource(R.string.home_greeting_no_name)
            },
            subtitle = stringResource(R.string.home_subtitle),
        )

        if (state.isLoading || coursesLoading) {
            LoadingIndicator(message = stringResource(R.string.home_loading))
        } else {
            WeeklyProgressCard(state, courses, onOpenRecap)

            if (coursesLoadFailed && courses.isEmpty()) {
                ErrorMessage(
                    message = stringResource(R.string.courses_load_error),
                    onRetry = onRetryCourses,
                )
            } else if (courses.isEmpty()) {
                EmptyState(
                    icon = Icons.Outlined.School,
                    title = stringResource(R.string.home_empty_courses_title),
                    message = stringResource(R.string.home_add_course_hint),
                    actionLabel = stringResource(R.string.home_add_course_action),
                    onAction = onOpenCourses,
                )
            } else {
                StartSessionCard(
                    courses = courses,
                    selectedCourseId = selectedCourseId,
                    onSelectCourse = { pickedCourseId = it },
                    onStartSession = { onStartSession(selectedCourseId) },
                )
            }

            DueSoonSection(state, onOpenCalendar)

            // Last session (tapping it opens its course)
            SessionSectionLabel(stringResource(R.string.home_last_session))
            val recent = state.recentSession
            if (recent == null) {
                EmptyState(
                    icon = Icons.Outlined.Timer,
                    title = stringResource(R.string.home_empty_sessions_title),
                    message = stringResource(R.string.home_no_sessions),
                    actionLabel = if (courses.isNotEmpty()) stringResource(R.string.home_launch_session) else null,
                    onAction = if (courses.isNotEmpty()) ({ onStartSession(selectedCourseId) }) else null,
                )
            } else {
                RecentSessionRow(recent, courses, onClick = { onOpenCourse(recent.courseId) })
            }
        }
    }
}

/** Progress ring for the weekly goal, this week's total, the streak, and time per course. */
@Composable
private fun WeeklyProgressCard(state: DashboardState, courses: List<Course>, onOpenRecap: () -> Unit) {
    // Goal progress as a whole-number percent
    val percent = (state.goalProgress * 100).toInt()
    val ringDescription = stringResource(R.string.home_goal_progress_description, percent)

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Progress ring with the percent in the middle
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.semantics { contentDescription = ringDescription },
                ) {
                    // Fills cyan to yellow as the week's goal is reached (T-40)
                    GradientProgressRing(
                        progress = state.goalProgress,
                        modifier = Modifier.size(96.dp),
                        strokeWidth = 10.dp,
                    )
                    Text(
                        stringResource(R.string.home_goal_percent, percent),
                        style = MaterialTheme.typography.titleMedium,
                        fontFamily = FontFamily.Monospace,
                    )
                }
                // This week's total, the goal and the streak
                Column(
                    modifier = Modifier
                        .padding(start = 16.dp)
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        stringResource(R.string.home_this_week),
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        formatStudyTime(state.weekSeconds),
                        style = MaterialTheme.typography.headlineMedium,
                        fontFamily = FontFamily.Serif,
                    )
                    Text(
                        stringResource(R.string.home_goal_summary, state.weeklyGoalHours),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (state.streakDays > 0) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Outlined.LocalFireDepartment,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.tertiary,
                            )
                            Text(
                                stringResource(R.string.home_streak, state.streakDays),
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(start = 4.dp),
                            )
                        }
                    }
                }
            }

            // Time per course, or a hint if nothing was studied yet
            if (state.weekByCourse.isEmpty()) {
                Text(
                    stringResource(R.string.home_no_time_this_week),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                state.weekByCourse.forEach { courseTime ->
                    CourseTimeBar(courseTime, weekSeconds = state.weekSeconds, courses = courses)
                }
            }

            // Opens the weekly recap charts (T-32)
            TextButton(onClick = onOpenRecap, modifier = Modifier.align(Alignment.End)) {
                Text(stringResource(R.string.recap_open))
            }
        }
    }
}

/** One course's share of this week's study time: "CS 300  ▓▓▓▓░░  1h 20m". */
@Composable
private fun CourseTimeBar(courseTime: CourseStudyTime, weekSeconds: Long, courses: List<Course>) {
    // This course's share of the week's total, drawn in the course's color
    val share = if (weekSeconds > 0) courseTime.seconds.toFloat() / weekSeconds else 0f
    val course = courses.firstOrNull { it.courseId == courseTime.courseId }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            courseLabel(courseTime.courseId, courses),
            style = MaterialTheme.typography.labelLarge,
            fontFamily = FontFamily.Monospace,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.width(88.dp),
        )
        LinearProgressIndicator(
            progress = { share },
            modifier = Modifier
                .weight(1f)
                .height(8.dp),
            color = course?.displayColor() ?: MaterialTheme.colorScheme.outline,
            // Plain gray track so only the course's own color stands out (T-40)
            trackColor = MaterialTheme.colorScheme.outlineVariant,
            strokeCap = StrokeCap.Round,
        )
        Text(
            formatStudyTime(courseTime.seconds),
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

/** Course chips and the button that opens the session prep screen for the chosen course. */
@Composable
private fun StartSessionCard(
    courses: List<Course>,
    selectedCourseId: String?,
    onSelectCourse: (String) -> Unit,
    onStartSession: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                stringResource(R.string.home_start_title),
                style = MaterialTheme.typography.titleMedium,
                // CITE: Gemini suggested implementing a modifier heading for accessibility - Nick
                modifier = Modifier.semantics { heading() }
            )

            // One chip per course
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                courses.forEach { course ->
                    FilterChip(
                        selected = course.courseId == selectedCourseId,
                        onClick = { onSelectCourse(course.courseId) },
                        label = { Text(course.courseName) },
                    )
                }
            }

            // The button label includes the chosen course
            val selectedCode = courses.firstOrNull { it.courseId == selectedCourseId }?.courseName
            Button(
                onClick = onStartSession,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            ) {
                Text(
                    if (selectedCode != null) {
                        stringResource(R.string.home_launch_session_course, selectedCode)
                    } else {
                        stringResource(R.string.home_launch_session)
                    }
                )
            }
        }
    }
}

/** Assignments and exams due in the next 7 days, from the Canvas calendar feed. */
@Composable
private fun DueSoonSection(state: DashboardState, onOpenCalendar: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.weight(1f)) {
            SessionSectionLabel(stringResource(R.string.home_due_soon))
        }
        TextButton(onClick = onOpenCalendar) {
            Text(stringResource(R.string.home_open_calendar))
        }
    }

    // Not connected, nothing due, or the list of deadlines
    when {
        !state.canvasConnected && state.upcoming.isEmpty() -> OutlinedCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(stringResource(R.string.home_connect_canvas), style = MaterialTheme.typography.bodyMedium)
                Button(onClick = onOpenCalendar) {
                    Text(stringResource(R.string.home_connect_canvas_action))
                }
            }
        }
        state.upcoming.isEmpty() -> Text(
            stringResource(R.string.home_nothing_due),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        else -> {
            state.upcoming.forEach { deadline -> DeadlineRow(deadline) }
            // How many more are due beyond the ones shown
            val more = state.upcomingCount - state.upcoming.size
            if (more > 0) {
                Text(
                    stringResource(R.string.home_more_due, more),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** One assignment or exam, e.g. "Problem set 8" / "Due Tomorrow at 11:59 PM · MATH 240". Also used on course pages. */
@Composable
fun DeadlineRow(deadline: UpcomingDeadline) {
    val zone = ZoneId.systemDefault()
    val today = LocalDate.now(zone)
    // "Today", "Tomorrow", or a short date
    val day = when (deadline.dueDate) {
        today -> stringResource(R.string.home_today)
        today.plusDays(1) -> stringResource(R.string.home_tomorrow)
        else -> deadline.dueDate.format(DateTimeFormatter.ofPattern("EEE, MMM d"))
    }
    // Add the time when the item has one
    val due = deadline.dueAtMillis?.let { millis ->
        val time = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)
            .withZone(zone)
            .format(Instant.ofEpochMilli(millis))
        stringResource(R.string.home_due_on_at, day, time)
    } ?: stringResource(R.string.home_due_on, day)

    /* In order to meet accessibility requirements, we implement a TalkBack feature
     * to read cards to the user. */
    /* CITE: Gemini provided the mergeDescendants = true parameter to the semantics call for all
     * outlined cards in this screen. */
    OutlinedCard(
        modifier = Modifier
            .fillMaxWidth()
            // Allow Talkback to be enabled for the deadline card
            .semantics(mergeDescendants = true) { }
    ) {
        ListItem(
            headlineContent = { Text(deadline.title, maxLines = 2, overflow = TextOverflow.Ellipsis) },
            supportingContent = {
                Text(listOf(due, deadline.courseLabel).filter { it.isNotBlank() }.joinToString(" · "))
            },
            leadingContent = {
                if (deadline.type == CalendarItemType.EXAM) {
                    Icon(Icons.Outlined.School, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                } else {
                    Icon(
                        Icons.AutoMirrored.Outlined.Assignment,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        )
    }
}

/** The most recent session. Tapping it opens that course's past sessions. */
@Composable
private fun RecentSessionRow(session: Session, courses: List<Course>, onClick: () -> Unit) {
    val courseCode = courseLabel(session.courseId, courses)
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
            .clickable(onClick = onClick)
            /* CITE: Gemini provided the mergeDescendants = true parameter to the semantics call for all
             * outlined cards in this screen. */
            // Allow Talkback to be enabled for users
            .semantics(mergeDescendants = true) { }
    ) {
        ListItem(
            overlineContent = { Text(courseCode, fontFamily = FontFamily.Monospace) },
            headlineContent = { Text(session.title.ifBlank { defaultTitle }) },
            supportingContent = { Text(summary) },
            leadingContent = { Icon(Icons.Outlined.Timer, contentDescription = null) },
            trailingContent = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        )
    }
}
