package com.cs407.studytrace.ui.screens.courses

import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.cs407.studytrace.ui.components.PlaceholderScaffold
import com.cs407.studytrace.ui.components.PlaceholderSection
import com.cs407.studytrace.ui.placeholderCourses

/** Courses hub: tap a course to open its detail screen. */
@Composable
fun CoursesScreen(
    onCourseClick: (courseId: String) -> Unit,
) {
    PlaceholderScaffold(title = "Courses") {
        placeholderCourses.forEach { course ->
            ListItem(
                modifier = Modifier.clickable { onCourseClick(course.id) },
                headlineContent = { Text(course.code) },
                supportingContent = { Text(course.title) },
                trailingContent = {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                },
            )
            HorizontalDivider()
        }
        PlaceholderSection("Add / rename / delete course")
    }
}
