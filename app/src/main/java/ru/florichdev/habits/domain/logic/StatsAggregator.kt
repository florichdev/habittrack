package ru.florichdev.habits.domain.logic

import ru.florichdev.habits.domain.model.DayStatus
import ru.florichdev.habits.domain.model.GoalType
import ru.florichdev.habits.domain.model.Habit
import ru.florichdev.habits.domain.model.HabitEntry
import ru.florichdev.habits.domain.model.HabitStats
import ru.florichdev.habits.domain.model.HabitType
import ru.florichdev.habits.domain.model.PausePeriod
import ru.florichdev.habits.domain.model.ProgressionSuggestion
import java.time.LocalDate
import kotlin.math.roundToInt

object StatsAggregator {

    fun computeHabitStats(
        habit: Habit,
        entries: List<HabitEntry>,
        pauses: List<PausePeriod>,
        today: LocalDate
    ): HabitStats {
        val byDay = entries.associateBy { it.epochDay }
        val score = HabitScoreCalculator.computeScorePercent(habit, byDay, pauses, today)
        val streak = StreakCalculator.calculate(habit, byDay, pauses, today)

        val rate7 = completionRate(habit, byDay, pauses, today, 7)
        val rate30 = completionRate(habit, byDay, pauses, today, 30)
        val rate90 = completionRate(habit, byDay, pauses, today, 90)

        var totalDone = 0
        var totalMin = 0
        var totalFrozen = 0
        val reasonCounts = linkedMapOf<String, Int>()

        for (e in entries) {
            when (e.status) {
                DayStatus.DONE -> totalDone++
                DayStatus.MIN_DONE -> totalMin++
                DayStatus.FROZEN -> totalFrozen++
                else -> {}
            }
            val r = e.skipReason?.trim()
            if (!r.isNullOrEmpty()) {
                reasonCounts[r] = (reasonCounts[r] ?: 0) + 1
            }
        }

        // Weekday breakdown over last 90 days (Mon=0 .. Sun=6)
        val weekdayDone = IntArray(7)
        val weekdayTotal = IntArray(7)
        val todayEpoch = today.toEpochDay()
        val windowStart = maxOf(habit.createdEpochDay, todayEpoch - 89L)
        for (d in windowStart..todayEpoch) {
            val date = LocalDate.ofEpochDay(d)
            val status = ScheduleEvaluator.resolveDayStatus(habit, d, byDay[d], pauses)
            if (status == DayStatus.FROZEN) continue
            val scheduled = ScheduleEvaluator.isScheduledOn(habit, date)
            val wd = date.dayOfWeek.value - 1
            if (status == DayStatus.DONE || status == DayStatus.MIN_DONE) {
                weekdayDone[wd]++
                weekdayTotal[wd]++
            } else if (scheduled && (d < todayEpoch || status == DayStatus.MISSED)) {
                weekdayTotal[wd]++
            }
        }
        val weekdayRates = (0..6).map { i ->
            if (weekdayTotal[i] == 0) 0f else (weekdayDone[i].toFloat() / weekdayTotal[i].toFloat())
        }

        val topReasons = reasonCounts.entries
            .sortedByDescending { it.value }
            .map { it.key to it.value }

        val suggestion = evaluateProgression(habit, entries)

        return HabitStats(
            habitScorePercent = score,
            streak = streak,
            rate7Days = rate7,
            rate30Days = rate30,
            rate90Days = rate90,
            totalDone = totalDone,
            totalMinDone = totalMin,
            totalFrozen = totalFrozen,
            weekdayRates = weekdayRates,
            skipReasons = topReasons,
            progressionSuggestion = suggestion
        )
    }

    fun completionRate(
        habit: Habit,
        byDay: Map<Long, HabitEntry>,
        pauses: List<PausePeriod>,
        today: LocalDate,
        days: Int
    ): Int {
        val todayEpoch = today.toEpochDay()
        val start = maxOf(habit.createdEpochDay, todayEpoch - (days - 1).toLong())
        if (start > todayEpoch) return 0

        var credited = 0.0
        var denom = 0
        for (d in start..todayEpoch) {
            val date = LocalDate.ofEpochDay(d)
            val status = ScheduleEvaluator.resolveDayStatus(habit, d, byDay[d], pauses)
            if (status == DayStatus.FROZEN) continue
            val scheduled = ScheduleEvaluator.isScheduledOn(habit, date)
            when (status) {
                DayStatus.DONE -> { credited += 1.0; denom += 1 }
                DayStatus.MIN_DONE -> { credited += 0.65; denom += 1 }
                DayStatus.MISSED -> { denom += 1 }
                DayStatus.NONE -> {
                    if (scheduled && d < todayEpoch) denom += 1
                }
                DayStatus.FROZEN -> {}
            }
        }
        return if (denom == 0) 0 else ((credited / denom.toDouble()) * 100.0).roundToInt().coerceIn(0, 100)
    }

    /**
     * Evaluates completion-based Smart Progression (never calendar-blind!).
     * Only triggers after N full DONE completions at/after progressionBaselineEpochDay.
     */
    fun evaluateProgression(habit: Habit, entries: List<HabitEntry>): ProgressionSuggestion? {
        if (!habit.progressionEnabled || habit.type != HabitType.NUMERIC) return null
        if (habit.progressionStep <= 0.0 || habit.progressionThreshold <= 0) return null

        val doneSinceBaseline = entries.count { e ->
            e.epochDay >= habit.progressionBaselineEpochDay && e.status == DayStatus.DONE
        }
        if (doneSinceBaseline < habit.progressionThreshold) return null

        val nextTarget = when (habit.goalType) {
            GoalType.AT_LEAST -> habit.targetValue + habit.progressionStep
            GoalType.AT_MOST -> (habit.targetValue - habit.progressionStep).coerceAtLeast(0.0)
        }
        if (nextTarget == habit.targetValue) return null

        return ProgressionSuggestion(
            habitId = habit.id,
            habitName = habit.name,
            currentTarget = habit.targetValue,
            suggestedTarget = nextTarget,
            unit = habit.unit,
            completedSinceBaseline = doneSinceBaseline,
            threshold = habit.progressionThreshold
        )
    }
}

