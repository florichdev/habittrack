package ru.florichdev.habits.domain.logic

import ru.florichdev.habits.domain.model.DayStatus
import ru.florichdev.habits.domain.model.Habit
import ru.florichdev.habits.domain.model.HabitEntry
import ru.florichdev.habits.domain.model.PausePeriod
import ru.florichdev.habits.domain.model.ScheduleType
import java.time.LocalDate
import kotlin.math.ceil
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
            // Symmetric weekly EMA: which days inside an ISO week you pick (Mon-Tue-Wed vs Fri-Sat-Sun)
            // never changes Habit Strength. In-progress current week never decays early.
            val weeklyQuota = habit.scheduleParam.coerceIn(1, 7)
            val weeklyMult = 0.5.pow((7.0 * sqrt(freq)) / 13.0)
            val firstWeekStart = LogicalClock.startOfIsoWeek(LocalDate.ofEpochDay(simStart)).toEpochDay()
            val currentWeekStart = LogicalClock.startOfIsoWeek(today).toEpochDay()

            var ws = firstWeekStart
            while (ws <= currentWeekStart) {
                val we = ws + 6L
                var activeDays = 0
                var weekCompleted = 0.0
                for (day in ws..we) {
                    if (day < simStart || day > todayEpoch) continue
                    val status = ScheduleEvaluator.resolveDayStatus(habit, day, entriesByDay[day], pauses)
                    if (status == DayStatus.FROZEN) continue
                    activeDays += 1
                    when (status) {
                        DayStatus.DONE -> weekCompleted += 1.0
                        DayStatus.MIN_DONE -> weekCompleted += MIN_DONE_WEIGHT
                        else -> {}
                    }
                }
                if (activeDays > 0) {
                    val effectiveQuota = if (we < todayEpoch) {
                        ceil(weeklyQuota * (activeDays / 7.0)).toInt().coerceIn(1, activeDays)
                    } else {
                        // Use full remaining week capacity for current in-progress week
                        val remaining = (we - maxOf(ws, simStart) + 1L).toInt().coerceIn(1, 7)
                        val totalInWeek = (minOf(we, todayEpoch) - maxOf(ws, simStart) + 1L).toInt().coerceIn(1, 7)
                        val frozenCount = (totalInWeek - activeDays).coerceAtLeast(0)
                        val available = (remaining - frozenCount).coerceAtLeast(activeDays)
                        ceil(weeklyQuota * (available / 7.0)).toInt().coerceIn(1, weeklyQuota)
                    }
                    val weekRate = (weekCompleted / effectiveQuota.toDouble()).coerceIn(0.0, 1.0)
                    if (we < todayEpoch) {
                        score = score * weeklyMult + weekRate * (1.0 - weeklyMult)
                    } else if (weekCompleted > 0.0) {
                        val candidate = score * weeklyMult + weekRate * (1.0 - weeklyMult)
                        score = if (weekCompleted >= effectiveQuota) candidate else maxOf(score, candidate)
                    }
                }
                ws += 7L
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

