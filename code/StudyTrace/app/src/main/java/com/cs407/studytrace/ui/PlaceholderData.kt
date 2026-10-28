package com.cs407.studytrace.ui

/**
 * Hard-coded courses so the placeholder screens have something to show and tap.
 * Delete this file once courses come from Firebase.
 */
data class PlaceholderCourse(
    val id: String,
    val code: String,
    val title: String,
)

val placeholderCourses = listOf(
    PlaceholderCourse(id = "cs300", code = "CS 300", title = "Programming II"),
    PlaceholderCourse(id = "math240", code = "MATH 240", title = "Discrete Mathematics"),
    PlaceholderCourse(id = "chem109", code = "CHEM 109", title = "Advanced General Chemistry"),
)

fun placeholderCourseById(id: String?): PlaceholderCourse? =
    placeholderCourses.firstOrNull { it.id == id }
