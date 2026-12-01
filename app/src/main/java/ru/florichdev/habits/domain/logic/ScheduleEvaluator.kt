package ru.florichdev.habits.domain.logic

import ru.florichdev.habits.domain.model.DayStatus
import ru.florichdev.habits.domain.model.GoalType
import ru.florichdev.habits.domain.model.Habit
import ru.florichdev.habits.domain.model.HabitEntry
import ru.florichdev.habits.domain.model.HabitType
import ru.florichdev.habits.domain.model.PausePeriod
import ru.florichdev.habits.domain.model.ScheduleType
import java.time.LocalDate

object ScheduleEvaluator {

    fun weekdayBit(dayOfWeekValue: Int): Int {
        // DayOfWeek.MONDAY.value == 1 -> bit 0; SUNDAY == 7 -> bit 6
        return 1 shl (dayOfWeekValue - 1).coerceIn(0, 6)
    }

    fun isScheduledOn(habit: Habit, date: LocalDate): Boolean {
        val epochDay = date.toEpochDay()
        if (epochDay < habit.createdEpochDay) return false
        return when (habit.scheduleType) {
            ScheduleType.DAILY -> true
            ScheduleType.WEEKDAYS -> {
                val mask = if (habit.scheduleParam <= 0) 127 else habit.scheduleParam
                (mask and weekdayBit(date.dayOfWeek.value)) != 0
            }
            ScheduleType.TIMES_PER_WEEK -> true // flexible days inside ISO week
            ScheduleType.EVERY_N_DAYS -> {
                val step = habit.scheduleParam.coerceAtLeast(2)
                val diff = epochDay - habit.createdEpochDay
                diff >= 0 && (diff % step.toLong() == 0L)
            }
        }
    }

    fun scheduledDaysPerWeek(habit: Habit): Double {
        return when (habit.scheduleType) {
            ScheduleType.DAILY -> 7.0
            ScheduleType.WEEKDAYS -> {
                val mask = if (habit.scheduleParam <= 0) 127 else habit.scheduleParam
                Integer.bitCount(mask and 127).coerceAtLeast(1).toDouble()
            }
            ScheduleType.TIMES_PER_WEEK -> habit.scheduleParam.coerceIn(1, 7).toDouble()
            ScheduleType.EVERY_N_DAYS -> 7.0 / habit.scheduleParam.coerceAtLeast(2).toDouble()
        }
    }

    fun isCoveredByPause(habitId: Long, epochDay: Long, pauses: List<PausePeriod>): Boolean {
        return pauses.any { p ->
            (p.habitId == null || p.habitId == habitId) &&
                epochDay in p.startEpochDay..p.endEpochDay
        }
    }

    fun evaluateNumericStatus(
        goalType: GoalType,
        value: Double,
        target: Double,
        minTarget: Double?
    ): DayStatus {
        return when (goalType) {
            GoalType.AT_LEAST -> {
                when {
                    value >= target -> DayStatus.DONE
                    minTarget != null && minTarget > 0.0 && value >= minTarget -> DayStatus.MIN_DONE
                    value <= 0.0 -> DayStatus.NONE
                    else -> DayStatus.MISSED
                }
            }
            GoalType.AT_MOST -> {
                // For AT_MOST: target is upper allowed limit (e.g. <= 2 cups coffee).
                // Optional minTarget is soft cap (e.g. <= 3 cups still counts as MIN_DONE).
                when {
                    value <= target -> DayStatus.DONE
                    minTarget != null && minTarget > target && value <= minTarget -> DayStatus.MIN_DONE
                    else -> DayStatus.MISSED
                }
            }
        }
    }

    /**
     * Resolves the effective status for a given habit on a given logical day,
     * respecting historical snapshots, active vacation/sick pauses, and AT_MOST semantics.
     */
    fun resolveDayStatus(
        habit: Habit,
        epochDay: Long,
        entry: HabitEntry?,
        pauses: List<PausePeriod>
    ): DayStatus {
        if (entry != null) {
            if (entry.status == DayStatus.FROZEN) return DayStatus.FROZEN
            if (entry.status == DayStatus.DONE || entry.status == DayStatus.MIN_DONE) {
                return entry.status
            }
            if (entry.status == DayStatus.MISSED) {
                // If pause covers this day and user didn't explicitly mark MISSED? Explicit entry wins unless NONE.
                return DayStatus.MISSED
            }
            if (habit.type == HabitType.NUMERIC && entry.value > 0.0) {
                return evaluateNumericStatus(
                    habit.goalType,
                    entry.value,
                    entry.targetSnapshot,
                    entry.minTargetSnapshot
                )
            }
        }
        if (isCoveredByPause(habit.id, epochDay, pauses)) {
            return DayStatus.FROZEN
        }
        return DayStatus.NONE
    }
}

