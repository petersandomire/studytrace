package com.cs407.studytrace.Helpers

import com.cs407.studytrace.data.local.CalenderData.CalendarEventEntity
import com.cs407.studytrace.data.model.Course
import com.cs407.studytrace.data.model.Session
import java.time.ZoneId
import kotlin.math.abs

// Rules and numbers for the Courses hub (T-38).
// Everything here is plain Kotlin so it can be unit tested without a phone.

const val MAX_COURSE_NAME_LENGTH = 24
const val MAX_COURSE_TITLE_LENGTH = 60

// How far ahead a course page looks for Canvas assignments and exams
const val COURSE_DEADLINE_DAYS = 30L

/** Colors a course can be given (ARGB). Used for the course avatar, chips and recap charts. */
val COURSE_COLORS: List<Int> = listOf(
    0xFF6750A4.toInt(), // purple
    0xFF2E7D32.toInt(), // green
    0xFF1565C0.toInt(), // blue
    0xFFC62828.toInt(), // red
    0xFFD84315.toInt(), // deep orange
    0xFF00838F.toInt(), // teal
    0xFFAD1457.toInt(), // pink
    0xFF6D4C41.toInt(), // brown
)

/** Total time and number of sessions saved for one course. */
data class CourseTotals(val seconds: Long = 0L, val sessionCount: Int = 0)

/** Trims a course name and collapses extra spaces: "  CS   407 " -> "CS 407". Null if blank or too long. */
fun cleanCourseName(text: String): String? =
    text.trim()
        .replace(Regex("\\s+"), " ")
        .takeIf { it.isNotEmpty() && it.length <= MAX_COURSE_NAME_LENGTH }

/** Cleans the optional full title the same way. Blank is fine (gives ""); null only when it's too long. */
fun cleanCourseTitle(text: String): String? =
    text.trim()
        .replace(Regex("\\s+"), " ")
        .takeIf { it.length <= MAX_COURSE_TITLE_LENGTH }

/**
 * True if another of the user's courses already has this name, ignoring case and spaces
 * ("cs407" matches "CS 407"). [exceptCourseId] skips the course being renamed.
 */
fun isDuplicateCourseName(name: String, courses: List<Course>, exceptCourseId: String? = null): Boolean {
    val key = courseNameKey(name)
    return courses.any { it.courseId != exceptCourseId && courseNameKey(it.courseName) == key }
}

// Name used to compare courses: no spaces, lower case
private fun courseNameKey(name: String): String =
    name.filterNot { it.isWhitespace() }.lowercase()

/** Courses in the order the app lists them: A to Z by name. */
fun sortCourses(courses: List<Course>): List<Course> =
    courses.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.courseName })

/** The name to show for a course id, or null if the user has no course with that id. */
fun courseNameFor(courseId: String, courses: List<Course>): String? =
    courses.firstOrNull { it.courseId == courseId }?.courseName

/** Total time studied and number of sessions for each course id. */
fun courseTotals(sessions: List<Session>): Map<String, CourseTotals> =
    sessions.groupBy { it.courseId }
        .mapValues { (_, courseSessions) -> CourseTotals(totalStudySeconds(courseSessions), courseSessions.size) }

/** Color for a new course: the first color no other course uses yet, or cycle through them once all are taken. */
fun nextCourseColor(courses: List<Course>, palette: List<Int> = COURSE_COLORS): Int {
    val used = courses.map { it.color }.toSet()
    return palette.firstOrNull { it !in used } ?: palette[courses.size % palette.size]
}

/** The color to draw a course with. Courses saved before colors existed (color 0) get a steady pick from the palette. */
fun courseColorOrDefault(course: Course, palette: List<Int> = COURSE_COLORS): Int =
    if (course.color != 0) course.color else palette[abs(course.courseId.hashCode() % palette.size)]

/** Canvas course tags from the synced calendar, A to Z with blanks and repeats removed. */
fun canvasCourseLabels(events: List<CalendarEventEntity>): List<String> =
    events.map { it.courseLabel.trim() }
        .filter { it.isNotEmpty() }
        .distinct()
        .sortedWith(String.CASE_INSENSITIVE_ORDER)

/** Assignments and exams for one linked Canvas course, due in the next [daysAhead] days, soonest first. */
fun courseDeadlines(
    events: List<CalendarEventEntity>,
    canvasLabel: String,
    nowMillis: Long,
    zone: ZoneId,
    daysAhead: Long = COURSE_DEADLINE_DAYS,
): List<UpcomingDeadline> {
    if (canvasLabel.isBlank()) return emptyList()
    val courseEvents = events.filter { it.courseLabel.trim() == canvasLabel.trim() }
    return upcomingDeadlines(courseEvents, nowMillis, zone, daysAhead)
}
