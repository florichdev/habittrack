package ru.florichdev.habits.domain.logic

import java.time.Clock
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.TemporalAdjusters

object LogicalClock {

    const val MIN_CUTOFF_HOUR = 0
    const val MAX_CUTOFF_HOUR = 5

    fun logicalDate(dateTime: LocalDateTime, cutoffHour: Int): LocalDate {
        val safeCutoff = cutoffHour.coerceIn(MIN_CUTOFF_HOUR, MAX_CUTOFF_HOUR)
        return if (dateTime.hour < safeCutoff) {
            dateTime.toLocalDate().minusDays(1)
        } else {
            dateTime.toLocalDate()
        }
    }

    fun logicalToday(cutoffHour: Int, clock: Clock = Clock.systemDefaultZone()): LocalDate {
        return logicalDate(LocalDateTime.now(clock), cutoffHour)
    }

    fun startOfIsoWeek(date: LocalDate): LocalDate {
        return date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    }
}

