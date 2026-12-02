package com.cs407.studytrace.ui.screens.session

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.cs407.studytrace.R
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/** A session length chosen on the prep screen, using the same limits as SessionViewModel.startTimer(). */
data class SessionLength(val hours: Int, val minutes: Int) {
    val totalSeconds: Int get() = hours * 3600 + minutes * 60
}

/**
 * Reads the hours and minutes text fields. Returns null when the length can't be used:
 * hours outside 0–23, minutes outside 0–59, something that isn't a number, or a total of zero.
 * A blank field counts as 0.
 */
fun parseSessionLength(hoursText: String, minutesText: String): SessionLength? {
    val hours = if (hoursText.isBlank()) 0 else hoursText.trim().toIntOrNull() ?: return null
    val minutes = if (minutesText.isBlank()) 0 else minutesText.trim().toIntOrNull() ?: return null
    if (hours !in 0..23 || minutes !in 0..59) return null
    if (hours == 0 && minutes == 0) return null
    return SessionLength(hours, minutes)
}

/**
 * Time actually studied: the planned length minus the time left on the timer.
 * Example (AC-01): a 60:00 timer stopped with 40:00 left gives 1200 seconds, shown as "20:00".
 */
fun studiedSeconds(plannedSeconds: Int, secondsRemaining: Int): Int {
    val planned = plannedSeconds.coerceAtLeast(0)
    return (planned - secondsRemaining).coerceIn(0, planned)
}

/** Formats seconds as "MM:SS", or "H:MM:SS" once it reaches an hour. 1200 -> "20:00", 5400 -> "1:30:00". */
fun formatClock(totalSeconds: Int): String {
    val safeSeconds = totalSeconds.coerceAtLeast(0)
    val hours = safeSeconds / 3600
    val minutes = (safeSeconds % 3600) / 60
    val seconds = safeSeconds % 60
    return if (hours == 0) {
        String.format(Locale.ROOT, "%02d:%02d", minutes, seconds)
    } else {
        String.format(Locale.ROOT, "%d:%02d:%02d", hours, minutes, seconds)
    }
}

/** Formats a start time like "Nov 10, 2026, 2:15 PM" in the phone's time zone and language. */
fun formatSessionDate(epochMillis: Long, zone: ZoneId = ZoneId.systemDefault()): String =
    DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
        .withZone(zone)
        .format(Instant.ofEpochMilli(epochMillis))

/** Formats study time for summaries: 12000 -> "3h 20m", 2700 -> "45m", 7200 -> "2h". Under a minute shows "0m". */
fun formatStudyTime(totalSeconds: Long): String {
    val totalMinutes = totalSeconds.coerceAtLeast(0L) / 60
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return when {
        hours == 0L -> "${minutes}m"
        minutes == 0L -> "${hours}h"
        else -> "${hours}h ${minutes}m"
    }
}

@Composable
fun partnersLabel(names: List<String>): String? = when (names.size) {
    0 -> null
    1 -> stringResource(R.string.partners_one, names[0])
    2 -> stringResource(R.string.partners_two, names[0], names[1])
    else -> stringResource(R.string.partners_many, names[0], names[1], names.size - 2)
}
