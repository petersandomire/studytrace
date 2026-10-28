package com.cs407.studytrace.ui.screens.session

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.cs407.studytrace.ui.components.PlaceholderScaffold
import com.cs407.studytrace.ui.components.PlaceholderSection
import com.cs407.studytrace.ui.placeholderCourseById

/** Placeholder focus session, launched from Home. courseId is null if no course was picked. */
@Composable
fun SessionScreen(
    courseId: String?,
    onEndSession: () -> Unit,
) {
    val courseCode = placeholderCourseById(courseId)?.code ?: "No course selected"

    PlaceholderScaffold(title = "Focus session", onBack = onEndSession) {
        Text(courseCode, style = MaterialTheme.typography.titleMedium)
        Text("25:00", style = MaterialTheme.typography.displayLarge)
        PlaceholderSection("Timer controls")
        PlaceholderSection("Photo traces")
        Button(onClick = onEndSession, modifier = Modifier.fillMaxWidth()) {
            Text("End session")
        }
    }
}
