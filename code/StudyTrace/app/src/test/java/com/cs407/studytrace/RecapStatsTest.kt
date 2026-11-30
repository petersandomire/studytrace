package com.cs407.studytrace

import com.cs407.studytrace.Helpers.CourseStudyTime
import com.cs407.studytrace.Helpers.chartGridStepHours
import com.cs407.studytrace.Helpers.chartMaxHours
import com.cs407.studytrace.Helpers.maxWeeksBack
import com.cs407.studytrace.Helpers.percentOf
import com.cs407.studytrace.Helpers.recapWeekStart
import com.cs407.studytrace.Helpers.weekRecap
import com.cs407.studytrace.data.model.Session
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/** Unit tests for the Weekly recap numbers in RecapStats.kt (T-32). */
class RecapStatsTest {

    // A fixed time zone and dates, so results don't change from day to day
    private val zone: ZoneId = ZoneId.of("America/Chicago")

    // Monday, Nov 30 2026 starts the week (Monday-first)
    private val monday: LocalDate = LocalDate.of(2026, 11, 30)

    private fun session(id: String, courseId: String, date: LocalDate, minutes: Long, hour: Int = 14) = Session(
        sessionId = id,
        courseId = courseId,
        title = "Session $id",
        durationSeconds = minutes * 60,
        startedAtMillis = LocalDateTime.of(date, LocalTime.of(hour, 0)).atZone(zone).toInstant().toEpochMilli(),
    )

    @Test
    fun weekRecap_totalsByCourseAndByDay() {
        val sessions = listOf(
            session("1", "cs", monday, 60),
            session("2", "math", monday, 30),
            session("3", "cs", monday.plusDays(2), 90),
            // Next week and the week before don't count toward this week
            session("4", "cs", monday.plusDays(7), 45),
            session("5", "math", monday.minusDays(3), 20),
        )
        val recap = weekRecap(sessions, monday, zone)

        assertEquals(180L * 60, recap.totalSeconds)
        assertEquals(3, recap.sessionCount)
        assertEquals(
            listOf(CourseStudyTime("cs", 150L * 60), CourseStudyTime("math", 30L * 60)),
            recap.byCourse,
        )
        assertEquals(7, recap.byDay.size)
        assertEquals(monday, recap.byDay.first().date)
        assertEquals(monday.plusDays(6), recap.weekEnd)
        assertEquals(90L * 60, recap.byDay[0].seconds)
        assertEquals(0L, recap.byDay[1].seconds)
        assertEquals(90L * 60, recap.byDay[2].seconds)
        assertEquals(2, recap.daysStudied)
    }

    @Test
    fun weekRecap_comparesWithTheWeekBefore() {
        val sessions = listOf(
            session("1", "cs", monday, 60),
            session("2", "cs", monday.minusDays(3), 20),
        )
        val recap = weekRecap(sessions, monday, zone)
        assertEquals(20L * 60, recap.previousWeekSeconds)
        assertEquals(40L * 60, recap.changeFromPreviousWeek)
    }

    @Test
    fun weekRecap_bestDayAndDailyAverage() {
        val sessions = listOf(
            session("1", "cs", monday, 30),
            session("2", "cs", monday.plusDays(3), 40),
            session("3", "math", monday.plusDays(3), 30),
        )
        val recap = weekRecap(sessions, monday, zone)
        assertEquals(monday.plusDays(3), recap.bestDay?.date)
        assertEquals(70L * 60, recap.bestDay?.seconds)
        assertEquals(100L * 60 / 7, recap.dailyAverageSeconds)
    }

    @Test
    fun weekRecap_emptyWeekHasNoBestDay() {
        val recap = weekRecap(emptyList(), monday, zone)
        assertEquals(0L, recap.totalSeconds)
        assertEquals(0, recap.daysStudied)
        assertNull(recap.bestDay)
    }

    @Test
    fun weekRecap_stacksADaysCoursesBiggestFirst() {
        val sessions = listOf(
            session("1", "math", monday, 20),
            session("2", "cs", monday, 50),
        )
        val day = weekRecap(sessions, monday, zone).byDay.first()
        assertEquals(listOf("cs", "math"), day.byCourse.map { it.courseId })
    }

    @Test
    fun recapWeekStart_goesBackWholeWeeks() {
        val thursday = monday.plusDays(3)
        assertEquals(monday, recapWeekStart(thursday, 0, DayOfWeek.MONDAY))
        assertEquals(monday.minusWeeks(2), recapWeekStart(thursday, 2, DayOfWeek.MONDAY))
        // Sunday-first locales start the week the day before
        assertEquals(monday.minusDays(1), recapWeekStart(thursday, 0, DayOfWeek.SUNDAY))
    }

    @Test
    fun maxWeeksBack_reachesTheWeekOfTheFirstSession() {
        val today = monday.plusDays(2)
        val sessions = listOf(
            session("1", "cs", monday.minusWeeks(3).plusDays(4), 30),
            session("2", "cs", monday, 30),
        )
        assertEquals(3, maxWeeksBack(sessions, today, DayOfWeek.MONDAY, zone))
        assertEquals(0, maxWeeksBack(emptyList(), today, DayOfWeek.MONDAY, zone))
    }

    @Test
    fun percentOf_roundsAndHandlesZero() {
        assertEquals(33, percentOf(1200, 3600))
        assertEquals(67, percentOf(2400, 3600))
        assertEquals(0, percentOf(100, 0))
    }

    @Test
    fun chartMaxHours_roundsUpToAReadableScale() {
        assertEquals(1, chartMaxHours(0))
        assertEquals(1, chartMaxHours(20L * 60))
        assertEquals(2, chartMaxHours(90L * 60))
        assertEquals(4, chartMaxHours(3L * 3600 + 1))
        assertEquals(6, chartMaxHours(5L * 3600))
        assertEquals(8, chartMaxHours(7L * 3600))
        assertEquals(12, chartMaxHours(9L * 3600))
    }

    @Test
    fun chartGridStep_keepsAboutFourLines() {
        assertEquals(1, chartGridStepHours(4))
        assertEquals(2, chartGridStepHours(6))
        assertEquals(2, chartGridStepHours(8))
        assertEquals(4, chartGridStepHours(12))
    }
}
