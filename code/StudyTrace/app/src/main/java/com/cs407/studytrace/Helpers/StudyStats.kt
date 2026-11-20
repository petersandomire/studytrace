package com.cs407.studytrace.Helpers

import com.cs407.studytrace.data.local.CalenderData.CalendarEventEntity
import com.cs407.studytrace.data.local.CalenderData.CalendarItemType
import com.cs407.studytrace.data.model.Session
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.temporal.TemporalAdjusters

// Numbers and rules shared by the Home dashboard (#22) and the Profile tab (#21).
// Everything here is plain Kotlin so it can be unit tested without a phone.

const val DEFAULT_WEEKLY_GOAL_HOURS = 10
const val MAX_WEEKLY_GOAL_HOURS = 80
const val MAX_DISPLAY_NAME_LENGTH = 40

/** Time studied for one course, used for the per-course bars on Home. */
data class CourseStudyTime(val courseId: String, val seconds: Long)

/** An assignment or exam coming up, shown under "Due soon" on Home. */
data class UpcomingDeadline(
    val id: String,
    val type: CalendarItemType,
    val title: String,
    val courseLabel: String,
    val dueDate: LocalDate,
    // null for all-day Canvas items, which are due by the end of dueDate
    val dueAtMillis: Long?,
)

/** The first day of the week containing [today] (a Sunday or Monday, depending on the phone's locale). */
fun startOfWeek(today: LocalDate, firstDayOfWeek: DayOfWeek): LocalDate =
    today.with(TemporalAdjusters.previousOrSame(firstDayOfWeek))

/** The day a session started on, in [zone]. Null for older sessions saved without a start time. */
fun Session.studyDate(zone: ZoneId): LocalDate? =
    if (startedAtMillis > 0) Instant.ofEpochMilli(startedAtMillis).atZone(zone).toLocalDate() else null

/** Sessions that started during the 7 days beginning on [weekStart]. */
fun sessionsInWeek(sessions: List<Session>, weekStart: LocalDate, zone: ZoneId): List<Session> {
    val weekEnd = weekStart.plusDays(7)
    return sessions.filter { session ->
        val date = session.studyDate(zone)
        date != null && !date.isBefore(weekStart) && date.isBefore(weekEnd)
    }
}

/** Total time studied across [sessions], in seconds. */
fun totalStudySeconds(sessions: List<Session>): Long =
    sessions.sumOf { it.durationSeconds.coerceAtLeast(0L) }

/** Time studied per course, most-studied course first. Courses with no time are left out. */
fun studyTimeByCourse(sessions: List<Session>): List<CourseStudyTime> =
    sessions.groupBy { it.courseId }
        .map { (courseId, courseSessions) -> CourseStudyTime(courseId, totalStudySeconds(courseSessions)) }
        .filter { it.seconds > 0 }
        .sortedByDescending { it.seconds }

/** How much of the weekly goal is done, from 0.0 to 1.0. Going past the goal still shows 1.0. */
fun weeklyGoalProgress(studiedSeconds: Long, goalHours: Int): Float {
    if (goalHours <= 0) return 0f
    return (studiedSeconds.toFloat() / (goalHours * 3600L)).coerceIn(0f, 1f)
}

/**
 * Days in a row with at least one session, counting back from today.
 * If nothing has been studied yet today, the streak counts back from yesterday,
 * so it doesn't drop to 0 every morning.
 */
fun studyStreakDays(sessions: List<Session>, today: LocalDate, zone: ZoneId): Int {
    val studyDays = sessions
        .filter { it.durationSeconds > 0 }
        .mapNotNull { it.studyDate(zone) }
        .toSet()
    var day = if (today in studyDays) today else today.minusDays(1)
    var streak = 0
    while (day in studyDays) {
        streak++
        day = day.minusDays(1)
    }
    return streak
}

/** The session that started most recently, or null if there are none. */
fun mostRecentSession(sessions: List<Session>): Session? =
    sessions.maxByOrNull { it.startedAtMillis }

/**
 * Assignments and exams that are still due between now and [daysAhead] days from today, soonest first.
 * All-day Canvas items are stored at midnight UTC on their due date, so their date is read in UTC
 * (the same way the Calendar tab reads them) and they stay "due" until that day is over.
 */
fun upcomingDeadlines(
    events: List<CalendarEventEntity>,
    nowMillis: Long,
    zone: ZoneId,
    daysAhead: Long = 7,
): List<UpcomingDeadline> {
    val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
    val lastDay = today.plusDays(daysAhead)
    return events
        .filter { it.type == CalendarItemType.ASSIGNMENT || it.type == CalendarItemType.EXAM }
        .map { event ->
            UpcomingDeadline(
                id = event.uid,
                type = event.type,
                title = event.title,
                courseLabel = event.courseLabel,
                dueDate = Instant.ofEpochMilli(event.startMillis)
                    .atZone(if (event.allDay) ZoneOffset.UTC else zone)
                    .toLocalDate(),
                dueAtMillis = if (event.allDay) null else event.startMillis,
            )
        }
        .filter { deadline ->
            val notPastDue = deadline.dueAtMillis?.let { it >= nowMillis } ?: !deadline.dueDate.isBefore(today)
            notPastDue && !deadline.dueDate.isAfter(lastDay)
        }
        .sortedWith(compareBy({ it.dueDate }, { it.dueAtMillis ?: Long.MAX_VALUE }))
}

/** Reads the weekly goal field. Returns null unless it's a whole number of hours from 1 to [MAX_WEEKLY_GOAL_HOURS]. */
fun parseWeeklyGoal(text: String): Int? =
    text.trim().toIntOrNull()?.takeIf { it in 1..MAX_WEEKLY_GOAL_HOURS }

/** Trims a new display name and collapses extra spaces. Returns null if it's blank or too long. */
fun cleanDisplayName(text: String): String? =
    text.trim()
        .replace(Regex("\\s+"), " ")
        .takeIf { it.isNotEmpty() && it.length <= MAX_DISPLAY_NAME_LENGTH }

/** First word of the display name, for the Home greeting: "Alex Rivera" -> "Alex". */
fun firstName(displayName: String): String =
    displayName.trim().substringBefore(' ')

/** Up to two initials for the Profile avatar: "Alex Rivera" -> "AR", "alex" -> "A". */
fun initials(displayName: String): String =
    displayName.trim()
        .split(Regex("\\s+"))
        .filter { it.isNotEmpty() }
        .take(2)
        .joinToString("") { it.first().uppercase() }
