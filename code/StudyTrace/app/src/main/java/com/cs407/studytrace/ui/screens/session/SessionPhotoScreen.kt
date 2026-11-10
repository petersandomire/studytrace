package com.cs407.studytrace.ui.screens.session

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.cs407.studytrace.R

/** Third step: where the photo of notes or a whiteboard will be taken once the camera task is done. */
@Composable
fun SessionPhotoScreen(
    onContinue: () -> Unit,
    onDiscard: () -> Unit,
) {
    var showDiscardDialog by rememberSaveable { mutableStateOf(false) }

    // The timer has already stopped here, so Back asks before throwing the session away
    BackHandler { showDiscardDialog = true }

    SessionScaffold(
        title = stringResource(R.string.session_photo_title),
        navigationIcon = Icons.Filled.Close,
        navigationLabel = stringResource(R.string.session_close),
        onNavigate = { showDiscardDialog = true },
    ) {
        SessionHeader(
            eyebrow = stringResource(R.string.session_photo_eyebrow),
            heading = stringResource(R.string.session_photo_heading),
            subtitle = stringResource(R.string.session_photo_subtitle),
        )

        // Stand-in for the camera preview
        OutlinedCard(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(4f / 3f),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    Icons.Outlined.PhotoCamera,
                    contentDescription = null,
                    modifier = Modifier.size(48.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.session_photo_placeholder),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }

        // Disabled until the camera task (M3) is done
        OutlinedButton(
            onClick = {},
            enabled = false,
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
        ) {
            Text(stringResource(R.string.session_take_photo))
        }

        Button(
            onClick = onContinue,
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
        ) {
            Text(stringResource(R.string.session_continue_review))
        }
    }

    if (showDiscardDialog) {
        DiscardSessionDialog(
            onConfirm = {
                showDiscardDialog = false
                onDiscard()
            },
            onDismiss = { showDiscardDialog = false },
        )
    }
}
