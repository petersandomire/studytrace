package com.cs407.studytrace.ui.screens.session

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.cs407.studytrace.data.SessionViewModel
import com.cs407.studytrace.ui.components.PlaceholderScaffold
import com.cs407.studytrace.ui.components.PlaceholderSection
import com.cs407.studytrace.ui.placeholderCourseById

/** Placeholder focus session, launched from Home. courseId is null if no course was picked. */
@Composable
fun SessionScreen(
    courseId: String?,
    onEndSession: () -> Unit,
    sessionViewModel: SessionViewModel = viewModel()
) {
    // Update the Ui's state consistently throughout the execution
    val uiState by sessionViewModel.uiState.collectAsStateWithLifecycle()

    val courseCode = placeholderCourseById(courseId)?.code ?: "No course selected"

    PlaceholderScaffold(title = "Focus session", onBack = onEndSession) {
        Text(courseCode, style = MaterialTheme.typography.titleMedium)

        // CITE: Google Gemini provided suggestions for using a Box for the UI
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(300.dp)
                .align(Alignment.CenterHorizontally)
        ) {
            // CITE: Google Gemini gave the implementation for the CircularProgressIndicator
            CircularProgressIndicator(
                progress =  { if (uiState.ringSeconds > 0.0) {
                        uiState.secondsRemaining.toFloat() / uiState.ringSeconds.toFloat()
                    } else {
                        0f
                   }
                },
                modifier = androidx.compose.ui.Modifier.matchParentSize(),
                strokeWidth = 8.dp,
                trackColor = Color.Blue,
            )

            Text(
                text =  sessionViewModel.formatTime(),
                style = MaterialTheme.typography.headlineMedium
            )
        }

        // A Row of Buttons
        Row(modifier =  Modifier.fillMaxWidth()
            .padding(vertical = 50.dp)
        ) {
            // Initially, if the timer isn't running, the Start and Reset buttons should display
            if (!uiState.timerRunning) {
                /* The start button. When clicked, it calls the startTimer() method in the
                   sessionViewModel to start the time. */
                Button(onClick = { sessionViewModel.startTimer(1, 0) }) {
                    Text("Start Timer")
                }

                // CITE: Google Gemini suggested adding a Spacer when Nick was struggling to spread out the UI
                Spacer(modifier = Modifier.width(8.dp))

                /* The reset button. When clicked, it calls the resetTimer() method in the
                   sessionViewModel to reset the time. */
                Button(onClick = { sessionViewModel.resetTimer()}) {
                    Text("Reset Timer")
                }
            } else {
                // When the timer is running, only a pause button should display
                Button(onClick = { sessionViewModel.pauseTimer() }) {
                    Text("Pause Timer")
                }
            }
        }


        PlaceholderSection("Photo traces")
        Button(onClick = onEndSession, modifier = Modifier.fillMaxWidth()) {
            Text("End session")
        }
    }
}
