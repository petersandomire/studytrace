package com.cs407.studytrace

import com.cs407.studytrace.Helpers.COURSE_COLORS
import com.cs407.studytrace.Helpers.CourseTotals
import com.cs407.studytrace.Helpers.canvasCourseLabels
import com.cs407.studytrace.Helpers.cleanCourseName
import com.cs407.studytrace.Helpers.cleanCourseTitle
import com.cs407.studytrace.Helpers.courseColorOrDefault
import com.cs407.studytrace.Helpers.courseDeadlines
import com.cs407.studytrace.Helpers.courseNameFor
import com.cs407.studytrace.Helpers.courseTotals
import com.cs407.studytrace.Helpers.isDuplicateCourseName
import com.cs407.studytrace.Helpers.nextCourseColor
import com.cs407.studytrace.Helpers.sortCourses
import com.cs407.studytrace.data.local.CalenderData.CalendarEventEntity
import com.cs407.studytrace.data.local.CalenderData.CalendarItemType
import com.cs407.studytrace.data.model.Course
import com.cs407.studytrace.data.model.Session
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/** Unit tests for the Courses hub rules in CourseRules.kt (T-38). */
class CourseRulesTest {

    private val zone: ZoneId = ZoneId.of("America/Chicago")
    private val today: LocalDate = LocalDate.of(2026, 11, 30)
    private val now: Long = millisAt(today, 12)

    private fun millisAt(date: LocalDate, hour: Int): Long =
        LocalDateTime.of(date, LocalTime.of(hour, 0)).atZone(zone).toInstant().toEpochMilli()

    private fun course(id: String, name: String, color: Int = 0) =
        Course(courseId = id, userId = "u1", courseName = name, color = color)

    private fun session(id: String, courseId: String, minutes: Long) =
        Session(sessionId = id, courseId = courseId, userId = "u1", durationSeconds = minutes * 60)

    private fun event(uid: String, label: String, type: CalendarItemType, date: LocalDate) = CalendarEventEntity(
        userId = "u1",
        uid = uid,
        type = type,
        title = uid,
        courseLabel = label,
        canvasContextId = "",
        startMillis = millisAt(date, 23),
        endMillis = millisAt(date, 23),
        allDay = false,
        location = "",
        description = "",
        url = "",
        fetchedAtMillis = 0L,
    )

    @Test
    fun cleanCourseName_trimsAndCollapsesSpaces() {
        assertEquals("CS 407", cleanCourseName("  CS    407 "))
    }

    @Test
    fun cleanCourseName_rejectsBlankAndTooLong() {
        assertNull(cleanCourseName("   "))
        assertNull(cleanCourseName("A".repeat(25)))
        assertEquals("A".repeat(24), cleanCourseName("A".repeat(24)))
    }

    @Test
    fun cleanCourseTitle_allowsBlankButNotTooLong() {
        assertEquals("", cleanCourseTitle("   "))
        assertEquals("Mobile Systems", cleanCourseTitle(" Mobile   Systems "))
        assertNull(cleanCourseTitle("x".repeat(61)))
    }

    @Test
    fun duplicateName_ignoresCaseAndSpaces() {
        val courses = listOf(course("a", "CS 407"), course("b", "MATH 234"))
        assertTrue(isDuplicateCourseName("cs407", courses))
        assertTrue(isDuplicateCourseName("Math 234", courses))
        assertFalse(isDuplicateCourseName("CS 400", courses))
    }

    @Test
    fun duplicateName_skipsTheCourseBeingRenamed() {
        val courses = listOf(course("a", "CS 407"))
        assertFalse(isDuplicateCourseName("cs 407", courses, exceptCourseId = "a"))
    }

    @Test
    fun sortCourses_isAlphabeticalIgnoringCase() {
        val sorted = sortCourses(listOf(course("1", "math 234"), course("2", "CS 407"), course("3", "LIS 201")))
        assertEquals(listOf("CS 407", "LIS 201", "math 234"), sorted.map { it.courseName })
    }

    @Test
    fun courseNameFor_returnsNullForDeletedCourse() {
        val courses = listOf(course("a", "CS 407"))
        assertEquals("CS 407", courseNameFor("a", courses))
        assertNull(courseNameFor("gone", courses))
    }

    @Test
    fun courseTotals_addsTimeAndCountsSessionsPerCourse() {
        val totals = courseTotals(
            listOf(session("1", "a", 30), session("2", "a", 45), session("3", "b", 20))
        )
        assertEquals(CourseTotals(seconds = 75 * 60, sessionCount = 2), totals["a"])
        assertEquals(CourseTotals(seconds = 20 * 60, sessionCount = 1), totals["b"])
        assertNull(totals["c"])
    }

    @Test
    fun nextCourseColor_picksFirstUnusedColor() {
        val courses = listOf(course("a", "A", COURSE_COLORS[0]), course("b", "B", COURSE_COLORS[1]))
        assertEquals(COURSE_COLORS[2], nextCourseColor(courses))
    }

    @Test
    fun nextCourseColor_cyclesWhenAllAreUsed() {
        val courses = COURSE_COLORS.mapIndexed { i, color -> course("$i", "C$i", color) }
        assertEquals(COURSE_COLORS[courses.size % COURSE_COLORS.size], nextCourseColor(courses))
    }

    @Test
    fun courseColorOrDefault_keepsSavedColorAndGivesOldCoursesOne() {
        assertEquals(COURSE_COLORS[3], courseColorOrDefault(course("a", "A", COURSE_COLORS[3])))
        val legacy = course("legacy-id", "Old")
        // Same course always gets the same palette color
        assertEquals(courseColorOrDefault(legacy), courseColorOrDefault(legacy))
        assertTrue(courseColorOrDefault(legacy) in COURSE_COLORS)
    }

    @Test
    fun canvasCourseLabels_areSortedWithoutBlanksOrRepeats() {
        val events = listOf(
            event("1", "MATH 234", CalendarItemType.ASSIGNMENT, today),
            event("2", "", CalendarItemType.EVENT, today),
            event("3", "CS 407", CalendarItemType.EXAM, today),
            event("4", "MATH 234", CalendarItemType.EXAM, today),
        )
        assertEquals(listOf("CS 407", "MATH 234"), canvasCourseLabels(events))
    }

    @Test
    fun courseDeadlines_onlyIncludesTheLinkedCourse() {
        val events = listOf(
            event("cs-hw", "CS 407", CalendarItemType.ASSIGNMENT, today.plusDays(2)),
            event("math-hw", "MATH 234", CalendarItemType.ASSIGNMENT, today.plusDays(1)),
            event("cs-exam", "CS 407", CalendarItemType.EXAM, today.plusDays(10)),
            event("cs-past", "CS 407", CalendarItemType.ASSIGNMENT, today.minusDays(1)),
            event("cs-far", "CS 407", CalendarItemType.ASSIGNMENT, today.plusDays(45)),
        )
        val ids = courseDeadlines(events, "CS 407", now, zone).map { it.id }
        assertEquals(listOf("cs-hw", "cs-exam"), ids)
    }

    @Test
    fun courseDeadlines_isEmptyWhenNotLinked() {
        val events = listOf(event("cs-hw", "CS 407", CalendarItemType.ASSIGNMENT, today.plusDays(2)))
        assertTrue(courseDeadlines(events, "", now, zone).isEmpty())
    }
}
