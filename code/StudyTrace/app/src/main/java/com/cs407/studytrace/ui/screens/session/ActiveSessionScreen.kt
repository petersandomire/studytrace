package com.cs407.studytrace.ui.screens.session

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cs407.studytrace.R
import com.cs407.studytrace.data.viewModel.SessionViewModel
import com.cs407.studytrace.ui.components.ErrorMessage

/**
 * Second step: the running countdown. Pause/Resume and End session drive SessionViewModel.
 * When the timer reaches 0:00, or the user taps End session, the session moves on to the photo step.
 */
@Composable
fun ActiveSessionScreen(
    // Name of the course this session is for, shown above the timer
    courseName: String,
    title: String,
    onFinished: (plannedSeconds: Int, studiedSeconds: Int) -> Unit,
    onDiscard: () -> Unit,
    sessionViewModel: SessionViewModel,
) {
    // Timer state, shared with the other session screens
    val uiState by sessionViewModel.uiState.collectAsStateWithLifecycle()
    var showDiscardDialog by rememberSaveable { mutableStateOf(false) }
    // Stops the screen from moving on twice (e.g. tapping End right as the timer reaches 0:00)
    var finished by rememberSaveable { mutableStateOf(false) }
    val courseCode = courseName
    val isPaused = !uiState.timerRunning && uiState.secondsRemaining > 0
    val live = uiState.live
    val canControl = live == null || live.canControl
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        sessionViewModel.liveEvent.collect { event -> snackbar.showSnackbar(event.message(context)) }
    }

    KeepScreenOn()
    // The system Back button asks before throwing the session away
    BackHandler { showDiscardDialog = true }

    // When the countdown reaches 0:00 by itself, the whole planned length was studied
    LaunchedEffect(uiState.secondsRemaining, uiState.timerRunning) {
        if (!finished && uiState.ringSeconds > 0 && uiState.secondsRemaining == 0 && !uiState.timerRunning) {
            finished = true
            onFinished(uiState.ringSeconds, uiState.ringSeconds)
        }
    }

    SessionScaffold(
        title = stringResource(R.string.session_active_title),
        navigationIcon = Icons.Filled.Close,
        navigationLabel = stringResource(R.string.session_close),
        onNavigate = { showDiscardDialog = true },
        snackbarHostState = snackbar,
    ) {
        // Course code and session title
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                courseCode,
                style = MaterialTheme.typography.labelLarge,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                title,
                style = MaterialTheme.typography.titleLarge,
                fontFamily = FontFamily.Serif,
                textAlign = TextAlign.Center,
                /* CITE: For the text composables in this screen, Gemini suggested adding
                 * modifier headings to meet accessibility requirements. */
                modifier = Modifier.semantics { heading() }
            )
        }

        val timerRingDesc = stringResource(R.string.session_timer_ring_description, sessionViewModel.formatTime())

        // CITE (from Nick's SessionScreen): Google Gemini suggested using a Box to hold the progress ring
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(280.dp)
                .align(Alignment.CenterHorizontally),
        ) {
            // CITE (from Nick's SessionScreen): Google Gemini gave the implementation for the CircularProgressIndicator
            // The ring shrinks from full to empty as the time runs down
            CircularProgressIndicator(
                progress = {
                    if (uiState.ringSeconds > 0) {
                        uiState.secondsRemaining.toFloat() / uiState.ringSeconds.toFloat()
                    } else {
                        0f
                    }
                },
                modifier = Modifier
                    .matchParentSize()
                    .semantics { contentDescription = timerRingDesc },
                strokeWidth = 10.dp,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                strokeCap = StrokeCap.Round,
            )
            // Time left, and the planned length (or "Paused")
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    sessionViewModel.formatTime(),
                    style = MaterialTheme.typography.displayMedium,
                    fontFamily = FontFamily.Monospace,
                )
                Text(
                    if (isPaused) {
                        stringResource(R.string.session_paused)
                    } else {
                        stringResource(R.string.session_of_planned, formatClock(uiState.ringSeconds))
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    /* CITE: In order to meet accessibility requirements related to Talkback,
                     * Gemini suggested to include a parameter that lets the user know the session
                     * is paused. */
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                )
            }
        }

        if (live != null) {
            live.people.forEach { person ->
                ParticipantRow(
                    person = person,
                    live = live,
                    onControlChange = { allowed -> sessionViewModel.setControl(person.uid, allowed) },
                )
            }
        }

        uiState.error?.let { error ->
            ErrorMessage(
                message = error,
                onDismiss = { sessionViewModel.clearError() },
            )
        }

        // Pause/Resume and End session buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Pause while running, Resume while paused
            if (uiState.timerRunning) {
                FilledTonalButton(
                    onClick = { sessionViewModel.onPauseTapped() },
                    enabled = canControl && !uiState.liveBusy,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                ) {
                    if (uiState.liveBusy) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Filled.Pause, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.session_pause))
                }
            } else {
                FilledTonalButton(
                    onClick = { sessionViewModel.onResumeTapped() },
                    enabled = canControl && !uiState.liveBusy && uiState.secondsRemaining > 0,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                ) {
                    if (uiState.liveBusy) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.session_resume))
                }
            }

            // End the session early with the time studied so far
            Button(
                onClick = {
                    if (!finished) {
                        finished = true
                        if (live != null) {
                            val ringSeconds = sessionViewModel.uiState.value.ringSeconds
                            val studied = sessionViewModel.leaveLiveSession()
                            onFinished(ringSeconds, studied)
                        } else {
                            sessionViewModel.pauseTimer()
                            // Read the latest values straight from the ViewModel
                            val state = sessionViewModel.uiState.value
                            onFinished(state.ringSeconds, studiedSeconds(state.ringSeconds, state.secondsRemaining))
                        }
                    }
                },
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
            ) {
                Icon(Icons.Filled.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(if (live != null) R.string.live_leave_session else R.string.session_end))
            }
        }

        if (live != null && !live.canControl) {
            Text(
                stringResource(R.string.live_no_control, live.hostName),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    // Confirm before throwing the session away
    if (showDiscardDialog) {
        DiscardSessionDialog(
            onConfirm = {
                showDiscardDialog = false
                sessionViewModel.resetTimer()
                onDiscard()
            },
            onDismiss = { showDiscardDialog = false },
        )
    }
}
