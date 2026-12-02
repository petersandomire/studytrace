package com.cs407.studytrace.ui.screens.session

import android.content.Context
import android.content.Intent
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cs407.studytrace.Helpers.initials
import com.cs407.studytrace.R
import com.cs407.studytrace.data.model.LiveRole
import com.cs407.studytrace.data.model.LiveStatus
import com.cs407.studytrace.data.model.MAX_PEOPLE
import com.cs407.studytrace.data.model.Participant
import com.cs407.studytrace.data.viewModel.LiveEvent
import com.cs407.studytrace.data.viewModel.LiveUi
import com.cs407.studytrace.data.viewModel.SessionViewModel
import com.cs407.studytrace.ui.components.ErrorMessage
import com.cs407.studytrace.ui.components.LoadingIndicator

@Composable
fun LobbyScreen(
    onStarted: (title: String, startedAtMillis: Long) -> Unit,
    onLeft: () -> Unit,
    sessionViewModel: SessionViewModel,
) {
    val uiState by sessionViewModel.uiState.collectAsStateWithLifecycle()
    val live = uiState.live
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    var started by rememberSaveable { mutableStateOf(false) }
    val leave = {
        sessionViewModel.leaveLiveSession()
        onLeft()
    }
    BackHandler { leave() }
    LaunchedEffect(Unit) {
        sessionViewModel.liveEvent.collect { event -> snackbar.showSnackbar(event.message(context)) }
    }
    LaunchedEffect(live?.status) {
        if (!started && live != null && live.status != LiveStatus.LOBBY) {
            started = true
            onStarted(live.title, System.currentTimeMillis())
        }
    }

    SessionScaffold(
        title = stringResource(R.string.lobby_title),
        navigationIcon = Icons.Filled.Close,
        navigationLabel = stringResource(R.string.lobby_leave),
        onNavigate = leave,
        snackbarHostState = snackbar,
    ) {
        if (live == null) {
            val error = uiState.error
            if (error != null) {
                ErrorMessage(
                    message = error,
                    onDismiss = { sessionViewModel.clearError() },
                )
                OutlinedButton(
                    onClick = leave,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                ) {
                    Text(stringResource(R.string.lobby_leave))
                }
            } else {
                LoadingIndicator(message = stringResource(R.string.lobby_loading))
            }
        } else {
            SessionSectionLabel(stringResource(R.string.lobby_share_label))
            Text(
                live.code.chunked(3).joinToString(" "),
                style = MaterialTheme.typography.displayMedium,
                fontFamily = FontFamily.Monospace,
            )
            OutlinedButton(
                onClick = { shareCode(context, live.code, live.title) },
                shape = RoundedCornerShape(8.dp),
            ) {
                Text(stringResource(R.string.lobby_share_button))
            }

            Text(
                live.title,
                style = MaterialTheme.typography.titleLarge,
                fontFamily = FontFamily.Serif,
                /* CITE: For the text composables in this screen, Gemini suggested adding
                 * modifier headings to meet accessibility requirements. */
                modifier = Modifier.semantics { heading() }
            )
            Text(
                stringResource(R.string.lobby_count, live.people.size, MAX_PEOPLE),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            live.people.forEach { person ->
                ParticipantRow(
                    person = person,
                    live = live,
                    onControlChange = { allowed -> sessionViewModel.setControl(person.uid, allowed) },
                )
            }
            uiState.error?.let {
                ErrorMessage(
                    message = it,
                    onDismiss = { sessionViewModel.clearError() },
                )
            }
            if (live.amHost) {
                Button(
                    onClick = { sessionViewModel.startLiveSession() },
                    enabled = !uiState.liveBusy,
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
                        Text(stringResource(R.string.lobby_starting))
                    } else {
                        Text(stringResource(R.string.lobby_start))
                    }
                }
            } else {
                Text(
                    stringResource(R.string.lobby_waiting, live.hostName),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
@Composable
fun ParticipantRow(person: Participant, live: LiveUi, onControlChange: (Boolean) -> Unit) {
    Row(
        /* CITE: Gemini provided the mergeDescendants = true parameter to the semantics call for all
         * outlined cards in this screen. */
        // Allow Talkback to be enabled for users
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) { },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.secondaryContainer,
            modifier = Modifier.size(36.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(initials(person.name), style = MaterialTheme.typography.labelLarge)
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                if (person.uid == live.myUid) stringResource(R.string.live_you, person.name) else person.name,
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                stringResource(
                    when (person.role) {
                        LiveRole.HOST -> R.string.live_role_host
                        LiveRole.CONTROLLER -> R.string.live_role_controller
                        else -> R.string.live_role_member
                    }
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (live.amHost && person.role != LiveRole.HOST) {
            Switch(checked = person.role == LiveRole.CONTROLLER, onCheckedChange = onControlChange)
        } }
}

fun LiveEvent.message(context: Context): String = when (this) {
    is LiveEvent.Joined -> context.getString(R.string.live_event_joined, name)
    is LiveEvent.Left -> context.getString(R.string.live_event_left, name)
    is LiveEvent.NewHost -> if (isMe) {
        context.getString(R.string.live_event_you_host)
    } else {
        context.getString(R.string.live_event_new_host, name)
    }
    is LiveEvent.Paused -> context.getString(R.string.live_event_paused, by)
    is LiveEvent.Resumed -> context.getString(R.string.live_event_resumed, by)
    LiveEvent.ControlGiven -> context.getString(R.string.live_event_control_given)
    LiveEvent.ControlTaken -> context.getString(R.string.live_event_control_taken)
    LiveEvent.Dropped -> context.getString(R.string.live_event_dropped)
}




private fun shareCode(context: Context, code: String, title: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, context.getString(R.string.lobby_share_text, title, code))
    }
    context.startActivity(Intent.createChooser(send, context.getString(R.string.lobby_share_chooser)))
}
