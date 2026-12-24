package ru.florichdev.habits.domain.logic

import ru.florichdev.habits.domain.model.DayStatus
import ru.florichdev.habits.domain.model.Habit
import ru.florichdev.habits.domain.model.HabitEntry
import ru.florichdev.habits.domain.model.PausePeriod
import ru.florichdev.habits.domain.model.ScheduleType
import ru.florichdev.habits.domain.model.StreakResult
import java.time.LocalDate
import kotlin.math.ceil

/**
 * Computes Current and Best streaks cleanly across all 4 schedule modes:
 * - DAILY / WEEKDAYS / EVERY_N_DAYS: counted in completed scheduled days.
 *   MIN_DONE increments and preserves streak; FROZEN passes through neutrally;
 *   rest days pass through neutrally; unmarked today grants grace until cutoff.
 * - TIMES_PER_WEEK: counted in consecutive successful ISO weeks (Mon..Sun).
 *   Frozen days proportionally lower that week's quota; current week grants grace
 *   as long as the remaining days can still reach the weekly quota.
 */
object StreakCalculator {

    fun calculate(
        habit: Habit,
        entriesByDay: Map<Long, HabitEntry>,
        pauses: List<PausePeriod>,
        today: LocalDate
    ): StreakResult {
        return if (habit.scheduleType == ScheduleType.TIMES_PER_WEEK) {
            calculateWeeklyStreak(habit, entriesByDay, pauses, today)
        } else {
            calculateDailyLikeStreak(habit, entriesByDay, pauses, today)
        }
    }

    private const val MAX_LOOKBACK_DAYS = 36_500L // 100-year safety cap against corrupt epochDay

    private fun calculateDailyLikeStreak(
        habit: Habit,
        entriesByDay: Map<Long, HabitEntry>,
        pauses: List<PausePeriod>,
        today: LocalDate
    ): StreakResult {
        val todayEpoch = today.toEpochDay()
        val earliestEntry = entriesByDay.keys.minOrNull()
        val rawStart = minOf(habit.createdEpochDay, earliestEntry ?: habit.createdEpochDay)
        val startEpoch = maxOf(rawStart, todayEpoch - MAX_LOOKBACK_DAYS)
        if (startEpoch > todayEpoch) return StreakResult(0, 0, inWeeks = false)

        var running = 0
        var best = 0

        for (day in startEpoch..todayEpoch) {
            val date = LocalDate.ofEpochDay(day)
            val scheduled = ScheduleEvaluator.isScheduledOn(habit, date)
            val status = ScheduleEvaluator.resolveDayStatus(habit, day, entriesByDay[day], pauses)

            when (status) {
                DayStatus.DONE, DayStatus.MIN_DONE -> {
                    running += 1
                    if (running > best) best = running
                }
                DayStatus.FROZEN -> {
                    // Vacation/sick freeze preserves current streak without adding to it
                }
                DayStatus.MISSED -> {
                    running = 0
                }
                DayStatus.NONE -> {
                    // Unmarked today has grace; past scheduled days break streak; rest days pass through
                    if (scheduled && day < todayEpoch) {
                        running = 0
                    }
                }
            }
        }

        return StreakResult(current = running, best = best, inWeeks = false)
    }

    private fun calculateWeeklyStreak(
        habit: Habit,
        entriesByDay: Map<Long, HabitEntry>,
        pauses: List<PausePeriod>,
        today: LocalDate
    ): StreakResult {
        val todayEpoch = today.toEpochDay()
        val earliestEntry = entriesByDay.keys.minOrNull()
        val rawStart = minOf(habit.createdEpochDay, earliestEntry ?: habit.createdEpochDay)
        val startEpoch = maxOf(rawStart, todayEpoch - MAX_LOOKBACK_DAYS)
        if (startEpoch > todayEpoch) return StreakResult(0, 0, inWeeks = true)

        val weeklyQuota = habit.scheduleParam.coerceIn(1, 7)
        val firstWeekStart = LogicalClock.startOfIsoWeek(LocalDate.ofEpochDay(startEpoch)).toEpochDay()
        val currentWeekStart = LogicalClock.startOfIsoWeek(today).toEpochDay()

        var runningWeeks = 0
        var bestWeeks = 0

        var ws = firstWeekStart
        while (ws <= currentWeekStart) {
            val we = ws + 6L
            var completed = 0
            var activeDays = 0
            var remainingActiveDaysInCurrentWeek = 0

            for (d in ws..we) {
                if (d < startEpoch) continue
                val status = ScheduleEvaluator.resolveDayStatus(habit, d, entriesByDay[d], pauses)
                if (status == DayStatus.FROZEN) continue

                activeDays += 1
                if (status == DayStatus.DONE || status == DayStatus.MIN_DONE) {
                    completed += 1
                } else if (ws == currentWeekStart && d >= todayEpoch && status != DayStatus.MISSED) {
                    remainingActiveDaysInCurrentWeek += 1
                }
            }

            if (activeDays == 0) {
                // Entire week frozen: preserve streak without incrementing
                ws += 7L
                continue
            }

            val effectiveQuota = ceil(weeklyQuota * (activeDays / 7.0)).toInt().coerceIn(1, activeDays)
            if (completed >= effectiveQuota) {
                runningWeeks += 1
                if (runningWeeks > bestWeeks) bestWeeks = runningWeeks
            } else if (ws == currentWeekStart) {
                // Current week still in progress: keep streak alive while quota remains achievable
                if (completed + remainingActiveDaysInCurrentWeek < effectiveQuota) {
                    runningWeeks = 0
                }
            } else {
                runningWeeks = 0
            }

            ws += 7L
        }

        return StreakResult(current = runningWeeks, best = bestWeeks, inWeeks = true)
    }
}

