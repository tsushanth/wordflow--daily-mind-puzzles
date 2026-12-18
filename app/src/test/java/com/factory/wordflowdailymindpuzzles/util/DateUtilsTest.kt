package com.factory.wordflowdailymindpuzzles.util

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset

class DateUtilsTest {

    private val utc = ZoneOffset.UTC

    @Test
    fun `one second before midnight returns 1`() {
        assertEquals(1L, DateUtils.secondsUntilNextPuzzle(LocalDateTime.of(2026, 12, 17, 23, 59, 59), utc))
    }

    @Test
    fun `exactly midnight returns a full day`() {
        assertEquals(86_400L, DateUtils.secondsUntilNextPuzzle(LocalDateTime.of(2026, 12, 17, 0, 0, 0), utc))
    }

    @Test
    fun `daylight saving spring forward day is 23 hours long`() {
        val newYork = ZoneId.of("America/New_York")
        assertEquals(23L * 3600, DateUtils.secondsUntilNextPuzzle(LocalDateTime.of(2026, 3, 8, 0, 0), newYork))
    }

    @Test
    fun `countdown is formatted as HH MM SS`() {
        assertEquals("05:12:33", DateUtils.formatCountdown(5 * 3600 + 12 * 60 + 33L))
        assertEquals("00:00:01", DateUtils.formatCountdown(1))
        assertEquals("24:00:00", DateUtils.formatCountdown(86_400))
    }

    @Test
    fun `spoken countdown reads hours and minutes`() {
        assertEquals("5 hours 12 minutes", DateUtils.spokenCountdown(5 * 3600 + 12 * 60 + 33L))
        assertEquals("1 hour 1 minute", DateUtils.spokenCountdown(3660))
        assertEquals("3 minutes", DateUtils.spokenCountdown(180))
        assertEquals("less than a minute", DateUtils.spokenCountdown(59))
    }
}
