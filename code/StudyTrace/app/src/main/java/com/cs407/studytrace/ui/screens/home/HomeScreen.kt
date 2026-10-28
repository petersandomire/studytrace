package com.cs407.studytrace.ui.screens.home

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.cs407.studytrace.ui.components.PlaceholderScaffold
import com.cs407.studytrace.ui.components.PlaceholderSection
import com.cs407.studytrace.ui.placeholderCourseById
import com.cs407.studytrace.ui.placeholderCourses

/**
 * Placeholder Home laid out in the same order as the wireframe:
 * greeting → weekly time → start session → assignments due → recent trace.
 * Only the "start session" card is interactive for now.
 */
@Composable
fun HomeScreen(
    onStartSession: (courseId: String?) -> Unit,
    onOpenProfile: () -> Unit,
) {
    var selectedCourseId by rememberSaveable { mutableStateOf(placeholderCourses.firstOrNull()?.id) }

    PlaceholderScaffold(
        title = "StudyTrace",
        actions = {
            IconButton(onClick = onOpenProfile) {
                Icon(Icons.Outlined.AccountCircle, contentDescription = "Profile")
            }
        },
    ) {
        Text("Ready to focus?", style = MaterialTheme.typography.headlineSmall)

        PlaceholderSection("Weekly study time + progress ring")

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Start next study session", style = MaterialTheme.typography.titleMedium)

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    placeholderCourses.forEach { course ->
                        FilterChip(
                            selected = course.id == selectedCourseId,
                            onClick = { selectedCourseId = course.id },
                            label = { Text(course.code) },
                        )
                    }
                }

                val selectedCode = placeholderCourseById(selectedCourseId)?.code
                Button(
                    onClick = { onStartSession(selectedCourseId) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(if (selectedCode != null) "Launch focus session · $selectedCode" else "Launch focus session")
                }
            }
        }

        PlaceholderSection("Assignments due")
        PlaceholderSection("Recent trace milestone")
    }
}
