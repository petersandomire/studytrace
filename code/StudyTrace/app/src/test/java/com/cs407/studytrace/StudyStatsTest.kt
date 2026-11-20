package com.cs407.studytrace

import com.cs407.studytrace.Helpers.CourseStudyTime
import com.cs407.studytrace.data.model.Session
import com.cs407.studytrace.Helpers.cleanDisplayName
import com.cs407.studytrace.Helpers.firstName
import com.cs407.studytrace.Helpers.initials
import com.cs407.studytrace.data.local.CalenderData.CalendarEventEntity
import com.cs407.studytrace.data.local.CalenderData.CalendarItemType
import com.cs407.studytrace.Helpers.mostRecentSession
import com.cs407.studytrace.Helpers.parseWeeklyGoal
import com.cs407.studytrace.Helpers.sessionsInWeek
import com.cs407.studytrace.Helpers.startOfWeek
import com.cs407.studytrace.Helpers.studyStreakDays
import com.cs407.studytrace.Helpers.studyTimeByCourse
import com.cs407.studytrace.Helpers.totalStudySeconds
import com.cs407.studytrace.Helpers.upcomingDeadlines
import com.cs407.studytrace.Helpers.weeklyGoalProgress
import com.cs407.studytrace.ui.screens.session.formatStudyTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset

/** Unit tests for the Home and Profile stats in StudyStats.kt. */
class StudyStatsTest {

    // A fixed time zone and date, so results don't change from day to day
    private val zone: ZoneId = ZoneId.of("America/Chicago")

    // Thursday, Nov 19 2026
    private val today: LocalDate = LocalDate.of(2026, 11, 19)

    // Helpers that build test sessions and Canvas events
    private fun millisAt(date: LocalDate, hour: Int, minute: Int = 0): Long =
        LocalDateTime.of(date, LocalTime.of(hour, minute)).atZone(zone).toInstant().toEpochMilli()

    private fun session(
        id: String,
        courseId: String,
        date: LocalDate,
        minutes: Long,
        hour: Int = 14,
    ) = Session(
        sessionId = id,
        courseId = courseId,
        title = "Session $id",
        durationSeconds = minutes * 60,
        startedAtMillis = millisAt(date, hour),
    )

    private fun event(
        uid: String,
        type: CalendarItemType,
        startMillis: Long,
        allDay: Boolean = false,
    ) = CalendarEventEntity(
        userId = "u1",
        uid = uid,
        type = type,
        title = uid,
        courseLabel = "CS 407",
        canvasContextId = "",
        startMillis = startMillis,
        endMillis = startMillis,
        allDay = allDay,
        location = "",
        description = "",
        url = "",
        fetchedAtMillis = 0L,
    )

    @Test
    fun startOfWeek_mondayWeek_goesBackToMonday() {
        assertEquals(LocalDate.of(2026, 11, 16), startOfWeek(today, DayOfWeek.MONDAY))
    }

    @Test
    fun startOfWeek_sundayWeek_goesBackToSunday() {
        assertEquals(LocalDate.of(2026, 11, 15), startOfWeek(today, DayOfWeek.SUNDAY))
    }

    @Test
    fun startOfWeek_onFirstDay_staysOnThatDay() {
        val monday = LocalDate.of(2026, 11, 16)
        assertEquals(monday, startOfWeek(monday, DayOfWeek.MONDAY))
    }

    @Test
    fun sessionsInWeek_keepsOnlyThisWeeksSessions() {
        val weekStart = LocalDate.of(2026, 11, 16)
        val sessions = listOf(
            session("lastSunday", "cs300", LocalDate.of(2026, 11, 15), 30, hour = 23),
            session("monday", "cs300", weekStart, 25, hour = 0),
            session("thursday", "math240", today, 45),
            session("nextMonday", "cs300", LocalDate.of(2026, 11, 23), 60),
            Session(sessionId = "noStartTime", courseId = "cs300", durationSeconds = 600),
        )
        val ids = sessionsInWeek(sessions, weekStart, zone).map { it.sessionId }
        assertEquals(listOf("monday", "thursday"), ids)
    }

    @Test
    fun totalStudySeconds_addsDurations_andIgnoresNegatives() {
        val sessions = listOf(
            session("a", "cs300", today, 20),
            session("b", "cs300", today, 40),
            Session(sessionId = "bad", durationSeconds = -100),
        )
        assertEquals(3600L, totalStudySeconds(sessions))
    }

    @Test
    fun studyTimeByCourse_groupsAndSortsMostStudiedFirst() {
        val sessions = listOf(
            session("a", "cs300", today, 20),
            session("b", "math240", today, 50),
            session("c", "cs300", today, 10),
            session("d", "chem109", today, 0),
        )
        assertEquals(
            listOf(CourseStudyTime("math240", 3000L), CourseStudyTime("cs300", 1800L)),
            studyTimeByCourse(sessions),
        )
    }

    @Test
    fun weeklyGoalProgress_isFractionOfGoal() {
        // 5 of 10 hours
        assertEquals(0.5f, weeklyGoalProgress(5 * 3600L, 10), 0.0001f)
    }

    @Test
    fun weeklyGoalProgress_capsAtOne_andHandlesNoGoal() {
        assertEquals(1f, weeklyGoalProgress(12 * 3600L, 10), 0.0001f)
        assertEquals(0f, weeklyGoalProgress(3600L, 0), 0.0001f)
    }

    @Test
    fun studyStreakDays_countsBackFromToday() {
        val sessions = listOf(
            session("today", "cs300", today, 25),
            session("yesterday", "cs300", today.minusDays(1), 25),
            session("twoDaysAgo", "cs300", today.minusDays(2), 25),
            session("gap", "cs300", today.minusDays(4), 25),
        )
        assertEquals(3, studyStreakDays(sessions, today, zone))
    }

    @Test
    fun studyStreakDays_noSessionYetToday_keepsYesterdaysStreak() {
        val sessions = listOf(
            session("yesterday", "cs300", today.minusDays(1), 25),
            session("twoDaysAgo", "cs300", today.minusDays(2), 25),
        )
        assertEquals(2, studyStreakDays(sessions, today, zone))
    }

    @Test
    fun studyStreakDays_brokenStreak_isZero() {
        val sessions = listOf(session("old", "cs300", today.minusDays(3), 25))
        assertEquals(0, studyStreakDays(sessions, today, zone))
    }

    @Test
    fun mostRecentSession_picksLatestStart() {
        val sessions = listOf(
            session("older", "cs300", today.minusDays(1), 25),
            session("newest", "math240", today, 25, hour = 9),
            session("middle", "cs300", today, 25, hour = 8),
        )
        assertEquals("newest", mostRecentSession(sessions)?.sessionId)
        assertNull(mostRecentSession(emptyList()))
    }

    @Test
    fun upcomingDeadlines_keepsAssignmentsAndExamsDueThisWeek_soonestFirst() {
        val now = millisAt(today, 12)
        val events = listOf(
            event("exam", CalendarItemType.EXAM, millisAt(today.plusDays(3), 9)),
            event("hw", CalendarItemType.ASSIGNMENT, millisAt(today, 23, 59)),
            event("lecture", CalendarItemType.EVENT, millisAt(today.plusDays(1), 10)),
            event("pastDue", CalendarItemType.ASSIGNMENT, millisAt(today, 9)),
            event("tooFar", CalendarItemType.ASSIGNMENT, millisAt(today.plusDays(8), 9)),
        )
        val ids = upcomingDeadlines(events, now, zone).map { it.id }
        assertEquals(listOf("hw", "exam"), ids)
    }

    @Test
    fun upcomingDeadlines_allDayItem_isDueUntilEndOfItsDay() {
        // Canvas stores all-day items at midnight UTC on the due date
        val dueToday = today.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()
        val dueYesterday = today.minusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()
        val events = listOf(
            event("allDayToday", CalendarItemType.ASSIGNMENT, dueToday, allDay = true),
            event("allDayYesterday", CalendarItemType.ASSIGNMENT, dueYesterday, allDay = true),
        )
        val deadlines = upcomingDeadlines(events, millisAt(today, 22), zone)
        assertEquals(listOf("allDayToday"), deadlines.map { it.id })
        assertEquals(today, deadlines.first().dueDate)
        assertNull(deadlines.first().dueAtMillis)
    }

    @Test
    fun parseWeeklyGoal_acceptsOneToEightyHours() {
        assertEquals(10, parseWeeklyGoal("10"))
        assertEquals(1, parseWeeklyGoal(" 1 "))
        assertEquals(80, parseWeeklyGoal("80"))
    }

    @Test
    fun parseWeeklyGoal_rejectsInvalidInput() {
        assertNull(parseWeeklyGoal("0"))
        assertNull(parseWeeklyGoal("81"))
        assertNull(parseWeeklyGoal(""))
        assertNull(parseWeeklyGoal("ten"))
        assertNull(parseWeeklyGoal("2.5"))
    }

    @Test
    fun cleanDisplayName_trimsAndCollapsesSpaces() {
        assertEquals("Alex Rivera", cleanDisplayName("  Alex    Rivera "))
    }

    @Test
    fun cleanDisplayName_rejectsBlankOrTooLong() {
        assertNull(cleanDisplayName("   "))
        assertNull(cleanDisplayName("a".repeat(41)))
    }

    @Test
    fun firstNameAndInitials_comeFromDisplayName() {
        assertEquals("Alex", firstName("Alex Rivera"))
        assertEquals("AR", initials("Alex Rivera"))
        assertEquals("A", initials("alex"))
        assertEquals("", initials(""))
    }

    @Test
    fun formatStudyTime_showsHoursAndMinutes() {
        assertEquals("3h 20m", formatStudyTime(12_000L))
        assertEquals("45m", formatStudyTime(2_700L))
        assertEquals("2h", formatStudyTime(7_200L))
        assertEquals("0m", formatStudyTime(59L))
        assertEquals("0m", formatStudyTime(-30L))
    }
}
