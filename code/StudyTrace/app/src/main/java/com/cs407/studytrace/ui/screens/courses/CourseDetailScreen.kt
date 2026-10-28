package com.cs407.studytrace.ui.screens.courses

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.cs407.studytrace.ui.components.PlaceholderScaffold
import com.cs407.studytrace.ui.components.PlaceholderSection
import com.cs407.studytrace.ui.placeholderCourseById

/** Detail screen for one course, pushed on top of the Courses tab. */
@Composable
fun CourseDetailScreen(
    courseId: String,
    onBack: () -> Unit,
) {
    val course = placeholderCourseById(courseId)

    PlaceholderScaffold(title = course?.code ?: "Course", onBack = onBack) {
        Text(course?.title ?: "Unknown course", style = MaterialTheme.typography.headlineSmall)
        Text("courseId = $courseId", style = MaterialTheme.typography.bodySmall)
        PlaceholderSection("Study plan")
        PlaceholderSection("Assignments + exams")
        PlaceholderSection("Past sessions")
    }
}
