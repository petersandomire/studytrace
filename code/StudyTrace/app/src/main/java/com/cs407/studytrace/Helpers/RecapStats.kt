package com.cs407.studytrace.Helpers

import com.cs407.studytrace.data.model.Session
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlin.math.ceil
import kotlin.math.roundToInt

// Numbers for the Weekly recap screen (T-32).
// Everything here is plain Kotlin so it can be unit tested without a phone.

/** Time studied on one day of the recap week, split by course (most-studied course first). */
data class DayStudyTime(val date: LocalDate, val byCourse: List<CourseStudyTime>) {
    val seconds: Long get() = byCourse.sumOf { it.seconds }
}

/** Everything the recap shows about one week. */
data class WeekRecap(
    val weekStart: LocalDate,
    val totalSeconds: Long,
    val sessionCount: Int,
    // Most-studied course first
    val byCourse: List<CourseStudyTime>,
    // Always 7 days, starting on weekStart
    val byDay: List<DayStudyTime>,
    val previousWeekSeconds: Long,
) {
    val weekEnd: LocalDate get() = weekStart.plusDays(6)
    val daysStudied: Int get() = byDay.count { it.seconds > 0 }
    val dailyAverageSeconds: Long get() = totalSeconds / 7
    // The day with the most study time, or null for an empty week
    val bestDay: DayStudyTime? get() = byDay.filter { it.seconds > 0 }.maxByOrNull { it.seconds }
    val changeFromPreviousWeek: Long get() = totalSeconds - previousWeekSeconds
}

/** Builds the recap for the week starting on [weekStart], plus the week before it for comparison. */
fun weekRecap(sessions: List<Session>, weekStart: LocalDate, zone: ZoneId): WeekRecap {
    val weekSessions = sessionsInWeek(sessions, weekStart, zone)
    val previousWeek = sessionsInWeek(sessions, weekStart.minusWeeks(1), zone)
    // Group the week's sessions by the day they started on
    val byDate = weekSessions.groupBy { it.studyDate(zone) }
    val byDay = (0L until 7L).map { offset ->
        val date = weekStart.plusDays(offset)
        DayStudyTime(date, studyTimeByCourse(byDate[date].orEmpty()))
    }
    return WeekRecap(
        weekStart = weekStart,
        totalSeconds = totalStudySeconds(weekSessions),
        sessionCount = weekSessions.size,
        byCourse = studyTimeByCourse(weekSessions),
        byDay = byDay,
        previousWeekSeconds = totalStudySeconds(previousWeek),
    )
}

/** First day of the week [weeksBack] weeks before the week that contains [today]. */
fun recapWeekStart(today: LocalDate, weeksBack: Int, firstDayOfWeek: DayOfWeek): LocalDate =
    startOfWeek(today, firstDayOfWeek).minusWeeks(weeksBack.toLong())

/** How many weeks back the recap can go: back to the week of the first saved session (0 if there are none). */
fun maxWeeksBack(sessions: List<Session>, today: LocalDate, firstDayOfWeek: DayOfWeek, zone: ZoneId): Int {
    val firstDay = sessions.mapNotNull { it.studyDate(zone) }.minOrNull() ?: return 0
    val weeks = ChronoUnit.WEEKS.between(startOfWeek(firstDay, firstDayOfWeek), startOfWeek(today, firstDayOfWeek))
    return weeks.toInt().coerceAtLeast(0)
}

/** [part] as a whole-number percent of [total]: 1200 of 3600 -> 33. 0 when total is 0. */
fun percentOf(part: Long, total: Long): Int =
    if (total <= 0) 0 else (part * 100.0 / total).roundToInt()

/**
 * Top of the hours axis on the daily chart: a round number of hours at or above the busiest day.
 * Always at least 1, so a week of short sessions still gets a readable scale.
 */
fun chartMaxHours(maxDaySeconds: Long): Int {
    val hours = ceil(maxDaySeconds / 3600.0).toInt()
    return when {
        hours <= 1 -> 1
        hours <= 2 -> 2
        hours <= 4 -> 4
        hours <= 6 -> 6
        hours <= 8 -> 8
        else -> ((hours + 3) / 4) * 4 // next multiple of 4
    }
}

/** Hours between grid lines on the daily chart, so there are never more than about 4 lines. */
fun chartGridStepHours(maxHours: Int): Int = when {
    maxHours <= 4 -> 1
    maxHours <= 8 -> 2
    else -> 4
}
