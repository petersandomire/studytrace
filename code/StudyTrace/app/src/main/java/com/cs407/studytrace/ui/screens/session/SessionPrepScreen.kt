package com.cs407.studytrace.ui.screens.session

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.cs407.studytrace.Helpers.notifications.TimerNotificationHelper
import com.cs407.studytrace.R
import com.cs407.studytrace.data.viewModel.SessionViewModel
import com.cs407.studytrace.data.model.Course
import com.cs407.studytrace.ui.components.EmptyState
import com.cs407.studytrace.ui.components.ErrorMessage
import com.cs407.studytrace.ui.components.LoadingIndicator

// Quick-pick lengths shown as chips above the hours/minutes fields
private val presetMinutes = listOf(25, 45, 60, 90)

private enum class PrepMode { Solo, Host, Join }

/**
 * First step of a study session: pick a course, say what you're working on, and choose a length.
 * "Start session" starts the countdown in SessionViewModel and moves to the active timer screen.
 */
@Composable
fun SessionPrepScreen(
    initialCourseId: String?,
    // The user's courses, from the shared CourseViewModel
    courses: List<Course>,
    coursesLoading: Boolean = false,
    coursesLoadFailed: Boolean = false,
    onRetryCourses: () -> Unit = {},
    onStart: (courseId: String, title: String, startedAtMillis: Long) -> Unit,
    onOpenLobby: (courseId: String, code: String) -> Unit,
    onBack: () -> Unit,
    onOpenCourses: () -> Unit,
    sessionViewModel: SessionViewModel = viewModel(),
) {
    val uiState by sessionViewModel.uiState.collectAsStateWithLifecycle()

    // Form fields (kept when the screen rotates)
    var pickedCourseId by rememberSaveable { mutableStateOf(initialCourseId) }
    // The chosen course, or the first course if none was chosen (or the chosen one was deleted)
    val selectedCourseId = pickedCourseId?.takeIf { id -> courses.any { it.courseId == id } }
        ?: courses.firstOrNull()?.courseId
    var focusText by rememberSaveable { mutableStateOf("") }
    var hoursText by rememberSaveable { mutableStateOf("0") }
    var minutesText by rememberSaveable { mutableStateOf("25") }
    var mode by rememberSaveable { mutableStateOf(PrepMode.Solo) }
    var codeText by rememberSaveable { mutableStateOf("") }

    // null when the fields don't make a usable length
    val length = parseSessionLength(hoursText, minutesText)
    val defaultTitle = stringResource(R.string.session_default_title)

    // Text field style without the underline
    val fieldColors = TextFieldDefaults.colors(
        focusedIndicatorColor = Color.Transparent,
        unfocusedIndicatorColor = Color.Transparent,
        disabledIndicatorColor = Color.Transparent,
    )

    val timerWorker: TimerNotificationHelper = TimerNotificationHelper(LocalContext.current)

    var showDndDialog by rememberSaveable { mutableStateOf(false) }

    val context = LocalContext.current

    SessionScaffold(
        title = stringResource(R.string.session_prep_title),
        navigationIcon = Icons.AutoMirrored.Filled.ArrowBack,
        navigationLabel = stringResource(R.string.session_back),
        onNavigate = onBack,
    ) {
        SessionHeader(
            eyebrow = stringResource(R.string.session_prep_eyebrow),
            heading = stringResource(R.string.session_prep_heading),
            subtitle = stringResource(R.string.session_prep_subtitle),
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PrepMode.entries.forEach { option ->
                FilterChip(
                    selected = mode == option,
                    onClick = { mode = option },
                    label = {
                        Text(
                            stringResource(
                                when (option) {
                                    PrepMode.Solo -> R.string.live_mode_solo
                                    PrepMode.Host -> R.string.live_mode_host
                                    PrepMode.Join -> R.string.live_mode_join
                                }
                            )
                        )
                    },
                )
            }
        }

        // Course
        SessionSectionLabel(stringResource(R.string.session_course_label))
        when {
            coursesLoading -> LoadingIndicator(message = stringResource(R.string.courses_loading))
            coursesLoadFailed && courses.isEmpty() -> ErrorMessage(
                message = stringResource(R.string.courses_load_error),
                onRetry = onRetryCourses,
            )
            courses.isEmpty() -> EmptyState(
                icon = Icons.Outlined.School,
                title = stringResource(R.string.courses_empty_title),
                message = stringResource(R.string.session_no_courses),
                actionLabel = stringResource(R.string.session_add_course),
                onAction = onOpenCourses,
            )
            else -> Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                courses.forEach { course ->
                    FilterChip(
                        selected = course.courseId == selectedCourseId,
                        onClick = { pickedCourseId = course.courseId },
                        label = { Text(course.courseName) },
                    )
                }
            }
        }

        if (mode == PrepMode.Join) {
            SessionSectionLabel(stringResource(R.string.live_code_label))
            OutlinedTextField(
                value = codeText,
                onValueChange = { newValue -> if (newValue.length <= 8) codeText = newValue.uppercase() },
                placeholder = { Text(stringResource(R.string.live_code_placeholder)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Characters,
                    imeAction = ImeAction.Done,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            // What the session is about (saved as the session's title)
            SessionSectionLabel(stringResource(R.string.session_focus_label))
            TextField(
                value = focusText,
                onValueChange = { focusText = it },
                placeholder = { Text(stringResource(R.string.session_focus_placeholder)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Done,
                ),
                shape = RoundedCornerShape(8.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth(),
            )

            // Session length: quick picks, or type hours and minutes
            SessionSectionLabel(stringResource(R.string.session_length_label))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                presetMinutes.forEach { minutes ->
                    FilterChip(
                        selected = length?.totalSeconds == minutes * 60,
                        onClick = {
                            hoursText = (minutes / 60).toString()
                            minutesText = (minutes % 60).toString()
                        },
                        label = { Text(stringResource(R.string.session_preset_minutes, minutes)) },
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // From Nick's SessionScreen: only accept up to two digits in each field
                OutlinedTextField(
                    value = hoursText,
                    onValueChange = { newValue ->
                        if (newValue.length <= 2 && newValue.all { c -> c.isDigit() }) hoursText = newValue
                    },
                    label = { Text(stringResource(R.string.session_hours_label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = minutesText,
                    onValueChange = { newValue ->
                        if (newValue.length <= 2 && newValue.all { c -> c.isDigit() }) minutesText = newValue
                    },
                    label = { Text(stringResource(R.string.session_minutes_label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                )
            }

            // Show the timer length, or an error if the fields aren't valid
            if (length != null) {
                Text(
                    stringResource(R.string.session_length_preview, formatClock(length.totalSeconds)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Text(
                    stringResource(R.string.session_length_error),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }

        uiState.error?.let {
            ErrorMessage(
                message = it,
                onDismiss = { sessionViewModel.clearError() },
            )
        }

        // Start session button (needs a course and a valid length)
        Button(
            onClick = {
                val courseId = selectedCourseId
                if (courseId != null) {
                    if (timerWorker.hasDndPermission()) {
                        sessionViewModel.clearError()
                        val title = focusText.trim().ifBlank { defaultTitle }
                        when (mode) {
                            PrepMode.Solo -> if (length != null) {
                                sessionViewModel.startTimer(length.hours, length.minutes)
                                // startTimer() refuses lengths it can't use, so only move on if the timer started
                                if (sessionViewModel.uiState.value.timerRunning) {
                                    onStart(courseId, title, System.currentTimeMillis())
                                }
                            }
                            PrepMode.Host -> if (length != null) {
                                sessionViewModel.hostLiveSession(title, length.hours, length.minutes) { code ->
                                    onOpenLobby(courseId, code)
                                }
                            }
                            PrepMode.Join -> sessionViewModel.joinLiveSession(codeText) { code ->
                                onOpenLobby(courseId, code)
                            }
                        }
                    } else {
                        showDndDialog = true
                    }
                }
            },
            enabled = selectedCourseId != null && !coursesLoading && !uiState.liveBusy &&
                (if (mode == PrepMode.Join) codeText.isNotBlank() else length != null),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
        ) {
            if (uiState.liveBusy) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.session_live_working))
            } else {
                Text(
                    stringResource(
                        when (mode) {
                            PrepMode.Solo -> R.string.session_start_button
                            PrepMode.Host -> R.string.live_create_button
                            PrepMode.Join -> R.string.live_join_button
                        }
                    )
                )
            }
        }

        if (showDndDialog) {
            AlertDialog(
                onDismissRequest = {
                    showDndDialog = false
                },
                title =  { Text("Do Not Disturb Access Required") },
                text = { Text("In order to stay focused while studying, StudyTrace needs to " +
                        "access the Do Not Disturb policy access in Settings") },
                confirmButton = {
                    TextButton(
                        onClick = {
                            context.startActivity(timerWorker.getDndPermissions())
                            showDndDialog = false
                        },
                        content = { Text("Allow") }
                    )
                },
                dismissButton =  {
                    TextButton(
                        onClick = {
                            showDndDialog = false
                        },
                        content = { Text("Don't Allow ") }
                    )
                }
            )
        }
    }
}
