package com.cs407.studytrace.ui.screens.session




import android.R
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.cs407.studytrace.data.SessionViewModel
import com.cs407.studytrace.ui.components.PlaceholderScaffold
import com.cs407.studytrace.ui.components.PlaceholderSection
import com.cs407.studytrace.ui.placeholderCourseById
import com.google.firebase.auth.FirebaseAuth


/** Placeholder focus session, launched from Home. courseId is null if no course was picked. */
@Composable
fun SessionScreen(
    courseId: String?,
    onEndSession: () -> Unit,
    sessionViewModel: SessionViewModel = viewModel()
) {
    // Update the Ui's state consistently throughout the execution
    val uiState by sessionViewModel.uiState.collectAsStateWithLifecycle()


    // Keep track of the hours that the user inputs into the hour text field
    var inputHours by remember { mutableStateOf("0") }


    // Keep track of the hours that the user inputs into the minutes text field
    var inputMinutes by remember { mutableStateOf("0")  }


    val courseCode = placeholderCourseById(courseId)?.code ?: "No course selected"


    PlaceholderScaffold(title = "Focus session", onBack = onEndSession) {
        Text(courseCode, style = MaterialTheme.typography.titleMedium)


        // CITE: Google Gemini provided suggestions for using a Box to store the progress ring in
        /* Create a box that allows the ring to be large enough, and center the ring in the middle
           of the screen */
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(300.dp)
                .align(Alignment.CenterHorizontally)
        ) {
            // CITE: Google Gemini gave the implementation for the CircularProgressIndicator
            CircularProgressIndicator(
                // If there is time left for the ring, set the progress as the ratio of the
                // seconds remaining to the total time stored in ringSeconds
                progress =  {
                    if (uiState.ringSeconds > 0.0) {
                        uiState.secondsRemaining.toFloat() / uiState.ringSeconds.toFloat()
                    } else {
                        0f
                    }
                },
                modifier = androidx.compose.ui.Modifier.matchParentSize(),
                strokeWidth = 8.dp,
                trackColor = Color.Blue,
            )


            // Place the time in the center of the ring
            Text(
                text =  sessionViewModel.formatTime(),
                style = MaterialTheme.typography.headlineLarge
            )
        }


        // TODO: Insert the input text fields for a custom duration


        if (!uiState.timerRunning) {


            Row(horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()) {


                Text(
                    text = "Select session time:",
                    fontWeight = FontWeight(700),
                    style = MaterialTheme.typography.headlineSmall
                )
            }


            Row(horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
                    .padding(vertical =  10.dp)


            ) {


                // Add an OutlinedTextField() for the hour
                OutlinedTextField(
                    value = inputHours,
                    /* CITE: Google Gemini gave me the callback to handle changes to the textbox
                       and to update the text in the timer when the user enters values in the textbox */
                    onValueChange =  { newValue ->
                        if (newValue.length <= 2 && newValue.all { c -> c.isDigit() }) {
                            inputHours = newValue
                            val hours = newValue.toIntOrNull() ?: 0
                            val minutes = inputMinutes.toIntOrNull() ?: 0
                            sessionViewModel.updateRingPreviewTime(hours, minutes)
                        }
                    },
                    label = { Text("Hours") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier =  Modifier.width(150.dp)
                )


                // Add an OutlinedTextField() for the minute
                OutlinedTextField(
                    value = inputMinutes,
                    /* CITE: Google Gemini gave me the callback to handle changes to the textbox
                       and to update the text in the timer when the user enters values in the textbox */
                    onValueChange = { newValue ->
                        if (newValue.length <= 2 && newValue.all { c -> c.isDigit() }) {
                            inputMinutes = newValue
                            val hours = inputHours.toIntOrNull() ?: 0
                            val minutes = newValue.toIntOrNull() ?: 0
                            sessionViewModel.updateRingPreviewTime(hours, minutes)
                        }
                    },
                    label = { Text("Minutes") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier =  Modifier.width(150.dp)
                )
            }
        }


        // A Row of Buttons for controlling the timer
        // CITE: Gemini gave me this line to add space between the buttons
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
            modifier =  Modifier.fillMaxWidth()
                .padding(vertical = 15.dp)
        ) {
            // Initially, if the timer isn't running, the Start and Reset buttons should display
            if (!uiState.timerRunning) {
                /* The start button. When clicked, it calls the startTimer() method in the
                   sessionViewModel to start the time. */
                /* CITE: Gemini told me to use the contentPadding parameter to increase the size of
                 * the buttons. */
                Button(onClick = {
                    // CITE: Gemini suggested to calling .toIntOrNull() or toInt() to handle input safely
                    val hours = inputHours.toIntOrNull() ?: 0
                    val minutes = inputMinutes.toIntOrNull() ?: 0
                    sessionViewModel.startTimer(hours, minutes)


                },
                    contentPadding = PaddingValues(horizontal =  36.dp, vertical =  26.dp),
                ) {
                    Text("Start Timer")
                }


                // CITE: Google Gemini suggested adding a Spacer when Nick was struggling to spread out the UI
                Spacer(modifier = Modifier.width(8.dp))


                /* The reset button. When clicked, it calls the resetTimer() method in the
                   sessionViewModel to reset the time. */
                Button(onClick = { sessionViewModel.resetTimer()},
                    contentPadding =  PaddingValues(horizontal =  36.dp, vertical =  26.dp)
                ) {
                    Text("Reset Timer")
                }
            } else {
                // When the timer is running, only a pause button should display
                Button(onClick = { sessionViewModel.pauseTimer() },
                    contentPadding =  PaddingValues(horizontal =  36.dp, vertical = 26.dp)
                ) {
                    Text("Pause Timer")
                }
            }
        }


        PlaceholderSection("Photo traces")
        Button(
            onClick = {
                val uid = FirebaseAuth.getInstance().currentUser?.uid
                if (uid != null) {
                   sessionViewModel.addSession(
                        courseId = courseId ?: "no-course",
                        userId = uid,
                        title = "$courseCode focus session",
                        photoUrls = emptyList()
                    )
                }
                onEndSession()
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("End session")
        }
    }
}
