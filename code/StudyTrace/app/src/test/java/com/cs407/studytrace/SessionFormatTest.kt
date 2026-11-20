package com.cs407.studytrace

import com.cs407.studytrace.ui.screens.session.SessionLength
import com.cs407.studytrace.ui.screens.session.formatClock
import com.cs407.studytrace.ui.screens.session.parseSessionLength
import com.cs407.studytrace.ui.screens.session.studiedSeconds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Unit tests for the session timer math and formatting in SessionFormat.kt. */
class SessionFormatTest {

    // AC-01: stopping a 60 minute timer when 40:00 is displayed records a "20:00 session"
    @Test
    fun sixtyMinuteTimerStoppedAt40MinutesLeft_records20Minutes() {
        val studied = studiedSeconds(plannedSeconds = 60 * 60, secondsRemaining = 40 * 60)
        assertEquals(20 * 60, studied)
        assertEquals("20:00", formatClock(studied))
    }

    @Test
    fun timerThatRanOut_recordsFullLength() {
        assertEquals(25 * 60, studiedSeconds(plannedSeconds = 25 * 60, secondsRemaining = 0))
    }

    @Test
    fun studiedTime_isNeverNegativeOrLongerThanPlanned() {
        assertEquals(0, studiedSeconds(plannedSeconds = 1500, secondsRemaining = 1600))
        assertEquals(1500, studiedSeconds(plannedSeconds = 1500, secondsRemaining = -10))
    }

    @Test
    fun formatClock_underAnHour_showsMinutesAndSeconds() {
        assertEquals("00:00", formatClock(0))
        assertEquals("00:59", formatClock(59))
        assertEquals("25:00", formatClock(1500))
    }

    @Test
    fun formatClock_anHourOrMore_showsHours() {
        assertEquals("1:00:00", formatClock(3600))
        assertEquals("1:30:05", formatClock(5405))
    }

    @Test
    fun formatClock_negativeSeconds_showsZero() {
        assertEquals("00:00", formatClock(-5))
    }

    @Test
    fun parseSessionLength_acceptsValidInput() {
        assertEquals(SessionLength(hours = 1, minutes = 30), parseSessionLength("1", "30"))
        assertEquals(SessionLength(hours = 0, minutes = 25), parseSessionLength("", "25"))
        assertEquals(5400, parseSessionLength("1", "30")?.totalSeconds)
    }

    @Test
    fun parseSessionLength_rejectsInvalidInput() {
        assertNull(parseSessionLength("0", "0"))   // zero length
        assertNull(parseSessionLength("24", "0"))  // more than 23 hours
        assertNull(parseSessionLength("0", "60"))  // 60 or more minutes
        assertNull(parseSessionLength("a", "5"))   // not a number
    }
}
