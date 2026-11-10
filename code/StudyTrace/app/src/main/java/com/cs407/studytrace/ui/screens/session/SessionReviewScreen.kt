package com.cs407.studytrace.ui.screens.session

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cs407.studytrace.R
import com.cs407.studytrace.data.SessionViewModel
import com.cs407.studytrace.ui.placeholderCourseById

/**
 * Last step: shows what will be saved. "Save session" stores it in Firestore through
 * SessionViewModel.saveCompletedSession(), then onSaved opens that course's detail screen.
 */
@Composable
fun SessionReviewScreen(
    courseId: String,
    title: String,
    startedAtMillis: Long,
    plannedSeconds: Int,
    studiedSeconds: Int,
    onSaved: () -> Unit,
    onBack: () -> Unit,
    onDiscard: () -> Unit,
    sessionViewModel: SessionViewModel,
) {
    val uiState by sessionViewModel.uiState.collectAsStateWithLifecycle()
    var showDiscardDialog by rememberSaveable { mutableStateOf(false) }
    // Only show save errors after the user has tried to save
    var saveAttempted by rememberSaveable { mutableStateOf(false) }
    val isSaving = saveAttempted && uiState.isLoading
    val courseCode = placeholderCourseById(courseId)?.code ?: courseId

    SessionScaffold(
        title = stringResource(R.string.session_review_title),
        navigationIcon = Icons.AutoMirrored.Filled.ArrowBack,
        navigationLabel = stringResource(R.string.session_back),
        onNavigate = onBack,
    ) {
        SessionHeader(
            eyebrow = stringResource(R.string.session_review_eyebrow),
            heading = stringResource(R.string.session_review_heading),
        )

        // Time studied, course and title
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    stringResource(R.string.session_time_studied),
                    style = MaterialTheme.typography.labelMedium,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    formatClock(studiedSeconds),
                    style = MaterialTheme.typography.displayMedium,
                    fontFamily = FontFamily.Monospace,
                )
                Text(courseCode, style = MaterialTheme.typography.titleMedium)
                Text(
                    title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Details
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ReviewDetailRow(stringResource(R.string.session_planned_length), formatClock(plannedSeconds))
                ReviewDetailRow(stringResource(R.string.session_started_at), formatSessionDate(startedAtMillis))
                ReviewDetailRow(stringResource(R.string.session_photos), stringResource(R.string.session_no_photos))
            }
        }

        if (saveAttempted && !uiState.isLoading && uiState.error != null) {
            Text(
                stringResource(R.string.session_save_error),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }

        Button(
            onClick = {
                saveAttempted = true
                sessionViewModel.saveCompletedSession(
                    courseId = courseId,
                    title = title,
                    startedAtMillis = startedAtMillis,
                    plannedSeconds = plannedSeconds,
                    studiedSeconds = studiedSeconds,
                    onSaved = { onSaved() },
                )
            },
            enabled = !isSaving,
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
        ) {
            if (isSaving) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
            } else {
                Text(stringResource(R.string.session_save))
            }
        }

        TextButton(
            onClick = { showDiscardDialog = true },
            enabled = !isSaving,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(R.string.session_discard_button), color = MaterialTheme.colorScheme.error)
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

/** One label/value line in the details card, e.g. "Planned length    25:00". */
@Composable
private fun ReviewDetailRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
    }
}
