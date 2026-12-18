package com.factory.wordflowdailymindpuzzles.util

import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

object DateUtils {
    private val formatter = DateTimeFormatter.ISO_LOCAL_DATE

    fun todayKey(): String = LocalDate.now().format(formatter)

    fun todayEpochDay(): Long = LocalDate.now().toEpochDay()

    /** Seconds until the next local midnight, when the next daily puzzle unlocks. DST-aware. */
    fun secondsUntilNextPuzzle(
        now: LocalDateTime = LocalDateTime.now(),
        zone: ZoneId = ZoneId.systemDefault()
    ): Long {
        val nextMidnight = now.toLocalDate().plusDays(1).atStartOfDay(zone)
        return Duration.between(now.atZone(zone), nextMidnight).seconds
    }

    /** Formats a countdown as HH:MM:SS. */
    fun formatCountdown(totalSeconds: Long): String {
        val s = totalSeconds.coerceAtLeast(0)
        return "%02d:%02d:%02d".format(s / 3600, (s % 3600) / 60, s % 60)
    }

    /** Screen-reader friendly countdown, e.g. "5 hours 12 minutes". */
    fun spokenCountdown(totalSeconds: Long): String {
        val s = totalSeconds.coerceAtLeast(0)
        val hours = s / 3600
        val minutes = (s % 3600) / 60
        if (hours == 0L && minutes == 0L) return "less than a minute"
        val parts = mutableListOf<String>()
        if (hours > 0) parts += "$hours ${if (hours == 1L) "hour" else "hours"}"
        if (minutes > 0) parts += "$minutes ${if (minutes == 1L) "minute" else "minutes"}"
        return parts.joinToString(" ")
    }
}
