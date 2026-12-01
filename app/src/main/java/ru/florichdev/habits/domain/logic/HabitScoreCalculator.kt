package ru.florichdev.habits.domain.logic

import ru.florichdev.habits.domain.model.DayStatus
import ru.florichdev.habits.domain.model.Habit
import ru.florichdev.habits.domain.model.HabitEntry
import ru.florichdev.habits.domain.model.PausePeriod
import ru.florichdev.habits.domain.model.ScheduleType
import java.time.LocalDate
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Loop Habit Tracker-inspired exponential moving average (EMA) Habit Strength calculator (0..100%).
 *
 * Key upgrades over plain streaks:
 * - DONE contributes 1.0
 * - MIN_DONE ("low-energy mode") contributes 0.65 (softly supports habit without zeroing momentum)
 * - FROZEN (vacation/sick pause) is completely neutral: zero decay
 * - Unscheduled rest days do not decay score; completing on a rest day adds bonus momentum
 */
object HabitScoreCalculator {

    private const val MIN_DONE_WEIGHT = 0.65

    fun computeScorePercent(
        habit: Habit,
        entriesByDay: Map<Long, HabitEntry>,
        pauses: List<PausePeriod>,
        today: LocalDate
    ): Int {
        val todayEpoch = today.toEpochDay()
        val earliestEntry = entriesByDay.keys.minOrNull()
        val startEpoch = minOf(habit.createdEpochDay, earliestEntry ?: habit.createdEpochDay)
        if (startEpoch > todayEpoch) return 0

        // Bound simulation window to last 365 days for O(1) guaranteed speed
        val simStart = maxOf(startEpoch, todayEpoch - 365L)

        val freq = (ScheduleEvaluator.scheduledDaysPerWeek(habit) / 7.0).coerceIn(0.05, 1.0)
        val multiplier = 0.5.pow(sqrt(freq) / 13.0)

        var score = 0.0

        if (habit.scheduleType == ScheduleType.TIMES_PER_WEEK) {
            // Smooth weekly-aware EMA: evaluate day-by-day using target/7 frequency,
            // treating days up to today neutrally if weekly quota is already met.
            val weeklyQuota = habit.scheduleParam.coerceIn(1, 7)
            var currentWeekStart = LogicalClock.startOfIsoWeek(LocalDate.ofEpochDay(simStart)).toEpochDay()
            var weekCompleted = 0.0

            for (day in simStart..todayEpoch) {
                val date = LocalDate.ofEpochDay(day)
                val ws = LogicalClock.startOfIsoWeek(date).toEpochDay()
                if (ws != currentWeekStart) {
                    currentWeekStart = ws
                    weekCompleted = 0.0
                }
                val status = ScheduleEvaluator.resolveDayStatus(habit, day, entriesByDay[day], pauses)
                when (status) {
                    DayStatus.DONE -> {
                        weekCompleted += 1.0
                        score = score * multiplier + 1.0 * (1.0 - multiplier)
                    }
                    DayStatus.MIN_DONE -> {
                        weekCompleted += MIN_DONE_WEIGHT
                        score = score * multiplier + MIN_DONE_WEIGHT * (1.0 - multiplier)
                    }
                    DayStatus.FROZEN -> { /* Neutral: no decay */ }
                    DayStatus.MISSED, DayStatus.NONE -> {
                        // Only decay on past days (or explicit MISSED) if weekly quota isn't already met
                        val isPastOrMissed = day < todayEpoch || status == DayStatus.MISSED
                        if (isPastOrMissed && weekCompleted < weeklyQuota) {
                            score *= multiplier
                        }
                    }
                }
            }
        } else {
            for (day in simStart..todayEpoch) {
                val date = LocalDate.ofEpochDay(day)
                val scheduled = ScheduleEvaluator.isScheduledOn(habit, date)
                val status = ScheduleEvaluator.resolveDayStatus(habit, day, entriesByDay[day], pauses)
                when (status) {
                    DayStatus.DONE -> {
                        score = score * multiplier + 1.0 * (1.0 - multiplier)
                    }
                    DayStatus.MIN_DONE -> {
                        score = score * multiplier + MIN_DONE_WEIGHT * (1.0 - multiplier)
                    }
                    DayStatus.FROZEN -> { /* Neutral: no decay */ }
                    DayStatus.MISSED -> {
                        score *= multiplier
                    }
                    DayStatus.NONE -> {
                        // Today is still in progress: don't penalize unmarked today yet
                        if (scheduled && day < todayEpoch) {
                            score *= multiplier
                        }
                    }
                }
            }
        }

        return (score * 100.0).roundToInt().coerceIn(0, 100)
    }
}

