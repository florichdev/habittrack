package ru.florichdev.habits

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.florichdev.habits.domain.logic.BackupSerializer
import ru.florichdev.habits.domain.logic.HabitScoreCalculator
import ru.florichdev.habits.domain.logic.LogicalClock
import ru.florichdev.habits.domain.logic.ScheduleEvaluator
import ru.florichdev.habits.domain.logic.StatsAggregator
import ru.florichdev.habits.domain.logic.StreakCalculator
import ru.florichdev.habits.domain.logic.VersionComparator
import ru.florichdev.habits.domain.model.BackupPayload
import ru.florichdev.habits.domain.model.DayStatus
import ru.florichdev.habits.domain.model.GoalType
import ru.florichdev.habits.domain.model.Habit
import ru.florichdev.habits.domain.model.HabitEntry
import ru.florichdev.habits.domain.model.HabitType
import ru.florichdev.habits.domain.model.PausePeriod
import ru.florichdev.habits.domain.model.ScheduleType
import ru.florichdev.habits.domain.model.TimeOfDay
import ru.florichdev.habits.ui.components.ReleaseBlock
import ru.florichdev.habits.ui.components.formatCisReleaseDate
import ru.florichdev.habits.ui.components.parseReleaseMarkdown
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime

class DomainMathTest {

    // -------------------------------------------------------------------------
    // 1. LogicalClock (day cutoff 00:00..05:00)
    // -------------------------------------------------------------------------

    @Test
    fun logicalClock_beforeAndAtCutoff() {
        val before = LocalDateTime.of(2026, 6, 15, 2, 59)
        val atCutoff = LocalDateTime.of(2026, 6, 15, 3, 0)
        val midnightCutoffZero = LocalDateTime.of(2026, 6, 15, 0, 5)

        assertEquals(LocalDate.of(2026, 6, 14), LogicalClock.logicalDate(before, cutoffHour = 3))
        assertEquals(LocalDate.of(2026, 6, 15), LogicalClock.logicalDate(atCutoff, cutoffHour = 3))
        assertEquals(LocalDate.of(2026, 6, 15), LogicalClock.logicalDate(midnightCutoffZero, cutoffHour = 0))
    }

    @Test
    fun logicalClock_clampsCutoffRange() {
        val lateMorning = LocalDateTime.of(2026, 6, 15, 6, 0)
        val earlyMorning = LocalDateTime.of(2026, 6, 15, 4, 30)
        // cutoff=10 is clamped to MAX_CUTOFF_HOUR=5
        assertEquals(LocalDate.of(2026, 6, 15), LogicalClock.logicalDate(lateMorning, cutoffHour = 10))
        assertEquals(LocalDate.of(2026, 6, 14), LogicalClock.logicalDate(earlyMorning, cutoffHour = 10))
    }

    // -------------------------------------------------------------------------
    // 2. ScheduleEvaluator (WEEKDAYS, EVERY_N_DAYS, AT_LEAST / AT_MOST)
    // -------------------------------------------------------------------------

    @Test
    fun scheduleEvaluator_weekdaysBitmaskAndEveryNDays() {
        val mon = LocalDate.of(2026, 6, 15) // Monday
        assertEquals(DayOfWeek.MONDAY, mon.dayOfWeek)

        // Mon (1) + Wed (4) + Fri (16) = 21
        val weekdayHabit = Habit(
            id = 1L,
            name = "Gym",
            scheduleType = ScheduleType.WEEKDAYS,
            scheduleParam = 1 or 4 or 16,
            createdEpochDay = mon.toEpochDay()
        )
        assertTrue(ScheduleEvaluator.isScheduledOn(weekdayHabit, mon))
        assertFalse(ScheduleEvaluator.isScheduledOn(weekdayHabit, mon.plusDays(1))) // Tue
        assertTrue(ScheduleEvaluator.isScheduledOn(weekdayHabit, mon.plusDays(2))) // Wed
        assertFalse(ScheduleEvaluator.isScheduledOn(weekdayHabit, mon.plusDays(3))) // Thu
        assertTrue(ScheduleEvaluator.isScheduledOn(weekdayHabit, mon.plusDays(4))) // Fri
        assertFalse(ScheduleEvaluator.isScheduledOn(weekdayHabit, mon.plusDays(5))) // Sat
        assertFalse(ScheduleEvaluator.isScheduledOn(weekdayHabit, mon.minusDays(1))) // before creation

        val every3 = Habit(
            id = 2L,
            name = "Water plants",
            scheduleType = ScheduleType.EVERY_N_DAYS,
            scheduleParam = 3,
            createdEpochDay = mon.toEpochDay()
        )
        assertTrue(ScheduleEvaluator.isScheduledOn(every3, mon))
        assertFalse(ScheduleEvaluator.isScheduledOn(every3, mon.plusDays(1)))
        assertFalse(ScheduleEvaluator.isScheduledOn(every3, mon.plusDays(2)))
        assertTrue(ScheduleEvaluator.isScheduledOn(every3, mon.plusDays(3)))
        assertTrue(ScheduleEvaluator.isScheduledOn(every3, mon.plusDays(6)))
    }

    @Test
    fun scheduleEvaluator_numericAtLeastAndAtMost() {
        // AT_LEAST: target 10, minTarget 2
        assertEquals(DayStatus.DONE, ScheduleEvaluator.evaluateNumericStatus(GoalType.AT_LEAST, 10.0, 10.0, 2.0))
        assertEquals(DayStatus.DONE, ScheduleEvaluator.evaluateNumericStatus(GoalType.AT_LEAST, 15.0, 10.0, 2.0))
        assertEquals(DayStatus.MIN_DONE, ScheduleEvaluator.evaluateNumericStatus(GoalType.AT_LEAST, 2.0, 10.0, 2.0))
        assertEquals(DayStatus.MIN_DONE, ScheduleEvaluator.evaluateNumericStatus(GoalType.AT_LEAST, 7.0, 10.0, 2.0))
        assertEquals(DayStatus.MISSED, ScheduleEvaluator.evaluateNumericStatus(GoalType.AT_LEAST, 1.0, 10.0, 2.0))
        assertEquals(DayStatus.NONE, ScheduleEvaluator.evaluateNumericStatus(GoalType.AT_LEAST, 0.0, 10.0, 2.0))

        // AT_MOST: target <= 2 cups, soft minTarget <= 3 cups
        assertEquals(DayStatus.DONE, ScheduleEvaluator.evaluateNumericStatus(GoalType.AT_MOST, 0.0, 2.0, 3.0))
        assertEquals(DayStatus.DONE, ScheduleEvaluator.evaluateNumericStatus(GoalType.AT_MOST, 2.0, 2.0, 3.0))
        assertEquals(DayStatus.MIN_DONE, ScheduleEvaluator.evaluateNumericStatus(GoalType.AT_MOST, 3.0, 2.0, 3.0))
        assertEquals(DayStatus.MISSED, ScheduleEvaluator.evaluateNumericStatus(GoalType.AT_MOST, 4.0, 2.0, 3.0))
    }

    // -------------------------------------------------------------------------
    // 3. HabitScoreCalculator (Loop-style EMA 0..100%)
    // -------------------------------------------------------------------------

    @Test
    fun habitScore_30DaysDoneClimbsHighAndSingleMissDecaysSlightly() {
        val start = LocalDate.of(2026, 5, 1)
        val habit = Habit(id = 1L, name = "Read", createdEpochDay = start.toEpochDay())

        val entries30 = (0L until 30L).associate { offset ->
            val ep = start.plusDays(offset).toEpochDay()
            ep to HabitEntry(habitId = 1L, epochDay = ep, status = DayStatus.DONE, value = 1.0)
        }
        val day30 = start.plusDays(29)
        val score30 = HabitScoreCalculator.computeScorePercent(habit, entries30, emptyList(), day30)
        assertTrue("30 consecutive DONE should reach >= 78%, got $score30", score30 >= 78)

        // Single explicit miss on day 31 should drop gently, not collapse to 0
        val day31 = start.plusDays(30)
        val entriesWithMiss = entries30 + (day31.toEpochDay() to HabitEntry(
            habitId = 1L,
            epochDay = day31.toEpochDay(),
            status = DayStatus.MISSED
        ))
        val scoreAfterMiss = HabitScoreCalculator.computeScorePercent(habit, entriesWithMiss, emptyList(), day31)
        assertTrue("Single miss should decay score ($scoreAfterMiss < $score30)", scoreAfterMiss < score30)
        assertTrue("Single miss should NOT wipe out habit strength ($scoreAfterMiss >= 70)", scoreAfterMiss >= 70)
    }

    @Test
    fun habitScore_minDoneContributes065AndFreezeHasZeroDecay() {
        val start = LocalDate.of(2026, 5, 1)
        val habit = Habit(id = 1L, name = "Pushups", createdEpochDay = start.toEpochDay())

        // 20 days DONE
        val entries20 = (0L until 20L).associate { offset ->
            val ep = start.plusDays(offset).toEpochDay()
            ep to HabitEntry(habitId = 1L, epochDay = ep, status = DayStatus.DONE, value = 10.0)
        }
        val day20 = start.plusDays(19)
        val scoreBeforeFreeze = HabitScoreCalculator.computeScorePercent(habit, entries20, emptyList(), day20)

        // 10 days global vacation pause right after
        val pause = PausePeriod(
            id = 1L,
            habitId = null,
            startEpochDay = start.plusDays(20).toEpochDay(),
            endEpochDay = start.plusDays(29).toEpochDay(),
            reason = "Vacation"
        )
        val day30 = start.plusDays(29)
        val scoreAfterFreeze = HabitScoreCalculator.computeScorePercent(habit, entries20, listOf(pause), day30)
        assertEquals("Vacation freeze must cause zero EMA decay", scoreBeforeFreeze, scoreAfterFreeze)

        // Compare 30 days of MIN_DONE vs 30 days of DONE
        val entriesMin = (0L until 30L).associate { offset ->
            val ep = start.plusDays(offset).toEpochDay()
            ep to HabitEntry(habitId = 1L, epochDay = ep, status = DayStatus.MIN_DONE, value = 2.0)
        }
        val scoreMin = HabitScoreCalculator.computeScorePercent(habit, entriesMin, emptyList(), start.plusDays(29))
        assertTrue("30 days MIN_DONE should build solid partial strength (45..65%), got $scoreMin", scoreMin in 45..65)
    }

    // -------------------------------------------------------------------------
    // 4. StreakCalculator (DAILY, WEEKDAYS, TIMES_PER_WEEK, EVERY_N_DAYS)
    // -------------------------------------------------------------------------

    @Test
    fun streak_dailyWithMinDoneFreezeAndGrace() {
        val start = LocalDate.of(2026, 6, 1)
        val habit = Habit(id = 1L, name = "Walk", createdEpochDay = start.toEpochDay())

        val entries = mutableMapOf<Long, HabitEntry>()
        // Days 0,1,2 DONE (3)
        for (i in 0L..2L) {
            val ep = start.plusDays(i).toEpochDay()
            entries[ep] = HabitEntry(habitId = 1L, epochDay = ep, status = DayStatus.DONE)
        }
        // Day 3 MIN_DONE (4)
        val d3 = start.plusDays(3).toEpochDay()
        entries[d3] = HabitEntry(habitId = 1L, epochDay = d3, status = DayStatus.MIN_DONE)
        // Days 4..5 FROZEN by pause (stays 4)
        val pause = PausePeriod(
            habitId = 1L,
            startEpochDay = start.plusDays(4).toEpochDay(),
            endEpochDay = start.plusDays(5).toEpochDay(),
            reason = "Sick"
        )
        // Day 6 DONE (5)
        val d6 = start.plusDays(6).toEpochDay()
        entries[d6] = HabitEntry(habitId = 1L, epochDay = d6, status = DayStatus.DONE)
        // Day 7 (today) unmarked -> grace keeps streak at 5!
        val today = start.plusDays(7)
        val streakGrace = StreakCalculator.calculate(habit, entries, listOf(pause), today)
        assertEquals(5, streakGrace.current)
        assertEquals(5, streakGrace.best)
        assertFalse(streakGrace.inWeeks)

        // Explicit MISSED on day 7 breaks current streak, preserves best=5
        entries[today.toEpochDay()] = HabitEntry(habitId = 1L, epochDay = today.toEpochDay(), status = DayStatus.MISSED)
        val streakBroken = StreakCalculator.calculate(habit, entries, listOf(pause), today)
        assertEquals(0, streakBroken.current)
        assertEquals(5, streakBroken.best)
    }

    @Test
    fun streak_weekdaysSkipsUnscheduledWeekend() {
        val mon = LocalDate.of(2026, 6, 15) // Mon
        // Mon..Fri bitmask = 1+2+4+8+16 = 31
        val habit = Habit(
            id = 2L,
            name = "Deep Work",
            scheduleType = ScheduleType.WEEKDAYS,
            scheduleParam = 31,
            createdEpochDay = mon.toEpochDay()
        )
        val entries = mutableMapOf<Long, HabitEntry>()
        // Complete Mon..Fri (5 days), skip Sat/Sun, complete next Mon (6th)
        for (offset in listOf(0L, 1L, 2L, 3L, 4L, 7L)) {
            val ep = mon.plusDays(offset).toEpochDay()
            entries[ep] = HabitEntry(habitId = 2L, epochDay = ep, status = DayStatus.DONE)
        }
        val nextMon = mon.plusDays(7)
        val streak = StreakCalculator.calculate(habit, entries, emptyList(), nextMon)
        assertEquals(6, streak.current)
        assertEquals(6, streak.best)
    }

    @Test
    fun streak_timesPerWeekConsecutiveWeeksFreezeAndCurrentWeekGrace() {
        val week1Mon = LocalDate.of(2026, 6, 1) // Monday
        assertEquals(DayOfWeek.MONDAY, week1Mon.dayOfWeek)

        val habit = Habit(
            id = 3L,
            name = "Run 3x/week",
            scheduleType = ScheduleType.TIMES_PER_WEEK,
            scheduleParam = 3,
            createdEpochDay = week1Mon.toEpochDay()
        )

        val entries = mutableMapOf<Long, HabitEntry>()
        // Week 1: 3 completions (Mon, Wed, Fri) -> 1 week
        for (d in listOf(0L, 2L, 4L)) {
            val ep = week1Mon.plusDays(d).toEpochDay()
            entries[ep] = HabitEntry(habitId = 3L, epochDay = ep, status = DayStatus.DONE)
        }
        // Week 2: 4 frozen days (Mon..Thu -> 3 active days -> effectiveQuota = ceil(3 * 3/7) = 2), complete 2 days (Fri, Sun) -> 2 weeks
        val week2Mon = week1Mon.plusWeeks(1)
        val pause = PausePeriod(
            habitId = 3L,
            startEpochDay = week2Mon.toEpochDay(),
            endEpochDay = week2Mon.plusDays(3).toEpochDay()
        )
        for (d in listOf(4L, 6L)) {
            val ep = week2Mon.plusDays(d).toEpochDay()
            entries[ep] = HabitEntry(habitId = 3L, epochDay = ep, status = DayStatus.MIN_DONE)
        }

        // Week 3 Wednesday: 1 completion so far, 4 days left (Wed..Sun -> remaining=4 >= need 2) -> grace keeps streak=2!
        val week3Wed = week1Mon.plusWeeks(2).plusDays(2)
        entries[week1Mon.plusWeeks(2).toEpochDay()] = HabitEntry(
            habitId = 3L,
            epochDay = week1Mon.plusWeeks(2).toEpochDay(),
            status = DayStatus.DONE
        )
        val streakGrace = StreakCalculator.calculate(habit, entries, listOf(pause), week3Wed)
        assertTrue(streakGrace.inWeeks)
        assertEquals(2, streakGrace.current)
        assertEquals(2, streakGrace.best)

        // Week 3 Saturday with still only 1 completion: only Sat & Sun left (1 + 2 = 3 >= 3, still achievable!)
        val week3Sat = week1Mon.plusWeeks(2).plusDays(5)
        val streakStillAchievable = StreakCalculator.calculate(habit, entries, listOf(pause), week3Sat)
        assertEquals(2, streakStillAchievable.current)

        // Week 3 Sunday with still only 1 completion: only Sun left (1 + 1 = 2 < 3 -> impossible, breaks!)
        val week3Sun = week1Mon.plusWeeks(2).plusDays(6)
        val streakImpossible = StreakCalculator.calculate(habit, entries, listOf(pause), week3Sun)
        assertEquals(0, streakImpossible.current)
        assertEquals(2, streakImpossible.best)
    }

    @Test
    fun streak_everyNDays() {
        val start = LocalDate.of(2026, 6, 1)
        val habit = Habit(
            id = 4L,
            name = "Stretch",
            scheduleType = ScheduleType.EVERY_N_DAYS,
            scheduleParam = 3,
            createdEpochDay = start.toEpochDay()
        )
        val entries = listOf(0L, 3L, 6L).associate { offset ->
            val ep = start.plusDays(offset).toEpochDay()
            ep to HabitEntry(habitId = 4L, epochDay = ep, status = DayStatus.DONE)
        }
        val streak = StreakCalculator.calculate(habit, entries, emptyList(), start.plusDays(8))
        assertEquals(3, streak.current)
        assertEquals(3, streak.best)
    }

    // -------------------------------------------------------------------------
    // 5. StatsAggregator & Smart Progression
    // -------------------------------------------------------------------------

    @Test
    fun statsAggregator_progressionTriggersStrictlyOnFullDoneThreshold() {
        val start = LocalDate.of(2026, 6, 1)
        val habit = Habit(
            id = 5L,
            name = "Pushups",
            type = HabitType.NUMERIC,
            goalType = GoalType.AT_LEAST,
            targetValue = 10.0,
            minTargetValue = 2.0,
            unit = "reps",
            createdEpochDay = start.toEpochDay(),
            progressionEnabled = true,
            progressionStep = 2.0,
            progressionThreshold = 5,
            progressionBaselineEpochDay = start.plusDays(2).toEpochDay()
        )

        // 2 DONE before baseline (must NOT count), 4 DONE after baseline, 3 MIN_DONE after baseline (must NOT count)
        val entries = mutableListOf<HabitEntry>()
        entries += HabitEntry(habitId = 5L, epochDay = start.toEpochDay(), status = DayStatus.DONE, value = 10.0)
        entries += HabitEntry(habitId = 5L, epochDay = start.plusDays(1).toEpochDay(), status = DayStatus.DONE, value = 10.0)
        for (d in 2L..5L) {
            entries += HabitEntry(habitId = 5L, epochDay = start.plusDays(d).toEpochDay(), status = DayStatus.DONE, value = 10.0)
        }
        for (d in 6L..8L) {
            entries += HabitEntry(habitId = 5L, epochDay = start.plusDays(d).toEpochDay(), status = DayStatus.MIN_DONE, value = 3.0)
        }

        // Only 4 full DONE since baseline -> null
        assertNull(StatsAggregator.evaluateProgression(habit, entries))

        // Add 5th full DONE since baseline -> triggers suggestion 10 -> 12!
        entries += HabitEntry(habitId = 5L, epochDay = start.plusDays(9).toEpochDay(), status = DayStatus.DONE, value = 10.0)
        val suggestion = StatsAggregator.evaluateProgression(habit, entries)
        assertNotNull(suggestion)
        assertEquals(10.0, suggestion!!.currentTarget, 0.001)
        assertEquals(12.0, suggestion.suggestedTarget, 0.001)
        assertEquals(5, suggestion.completedSinceBaseline)
    }

    @Test
    fun statsAggregator_ratesAndSkipReasonsSorted() {
        val start = LocalDate.of(2026, 6, 1)
        val habit = Habit(id = 6L, name = "Read", createdEpochDay = start.toEpochDay())
        val entries = listOf(
            HabitEntry(habitId = 6L, epochDay = start.toEpochDay(), status = DayStatus.DONE),
            HabitEntry(habitId = 6L, epochDay = start.plusDays(1).toEpochDay(), status = DayStatus.MISSED, skipReason = "Устал"),
            HabitEntry(habitId = 6L, epochDay = start.plusDays(2).toEpochDay(), status = DayStatus.MISSED, skipReason = "Забыл"),
            HabitEntry(habitId = 6L, epochDay = start.plusDays(3).toEpochDay(), status = DayStatus.MISSED, skipReason = "Устал"),
            HabitEntry(habitId = 6L, epochDay = start.plusDays(4).toEpochDay(), status = DayStatus.DONE)
        )
        val stats = StatsAggregator.computeHabitStats(habit, entries, emptyList(), start.plusDays(4))
        assertEquals(2, stats.totalDone)
        assertEquals(40, stats.rate7Days) // 2 / 5 = 40%
        assertEquals(listOf("Устал" to 2, "Забыл" to 1), stats.skipReasons)
        assertEquals(7, stats.weekdayRates.size)
    }

    // -------------------------------------------------------------------------
    // 6. BackupSerializer (JSON round-trip, 5 MB guard, CSV BOM & Formula Guard)
    // -------------------------------------------------------------------------

    @Test
    fun backupSerializer_jsonRoundTripPreservesSnapshotsAndRejectsOversized() {
        val habit = Habit(
            id = 10L,
            name = "Pushups",
            type = HabitType.NUMERIC,
            goalType = GoalType.AT_LEAST,
            targetValue = 12.0,
            minTargetValue = 2.0,
            minGoalLabel = "2 отжимания",
            stepValue = 2.0,
            unit = "раз",
            scheduleType = ScheduleType.DAILY,
            timeOfDay = TimeOfDay.MORNING,
            category = "Спорт",
            createdEpochDay = 20600L,
            reminderHour = 8,
            reminderMinute = 30,
            progressionEnabled = true,
            progressionStep = 2.0,
            progressionThreshold = 14,
            progressionBaselineEpochDay = 20605L
        )
        val entry = HabitEntry(
            habitId = 10L,
            epochDay = 20601L,
            status = DayStatus.DONE,
            value = 10.0,
            targetSnapshot = 10.0, // old target snapshot before progression
            minTargetSnapshot = 2.0,
            skipReason = null,
            note = "Felt great"
        )
        val pause = PausePeriod(
            habitId = null,
            startEpochDay = 20610L,
            endEpochDay = 20615L,
            reason = "Отпуск"
        )
        val payload = BackupPayload(
            schemaVersion = 1,
            habits = listOf(habit),
            entries = listOf(entry),
            pauses = listOf(pause),
            skipReasons = listOf("Устал", "Болел")
        )

        val json = BackupSerializer.toJson(payload)
        val restored = BackupSerializer.fromJson(json).getOrThrow()

        assertEquals(1, restored.habits.size)
        assertEquals("Pushups", restored.habits[0].name)
        assertEquals(12.0, restored.habits[0].targetValue, 0.001)
        assertEquals(8, restored.habits[0].reminderHour)
        assertEquals(30, restored.habits[0].reminderMinute)

        assertEquals(1, restored.entries.size)
        assertEquals(10.0, restored.entries[0].targetSnapshot, 0.001)
        assertEquals(2.0, restored.entries[0].minTargetSnapshot!!, 0.001)
        assertEquals("Felt great", restored.entries[0].note)

        assertEquals(1, restored.pauses.size)
        assertNull(restored.pauses[0].habitId)
        assertEquals(listOf("Устал", "Болел"), restored.skipReasons)

        // Reject >5 MB payload
        val oversized = "x".repeat(BackupSerializer.MAX_IMPORT_BYTES + 10)
        assertTrue(BackupSerializer.fromJson(oversized).isFailure)
    }

    @Test
    fun backupSerializer_csvHasBomSemicolonAndFormulaInjectionGuard() {
        val habit = Habit(id = 1L, name = "=SUM(A1:A5)", category = "@work", unit = "min")
        val entries = listOf(
            HabitEntry(
                habitId = 1L,
                epochDay = LocalDate.of(2026, 6, 15).toEpochDay(),
                status = DayStatus.MISSED,
                value = 0.0,
                targetSnapshot = 20.0,
                skipReason = "+cmd|' /C calc'!A0",
                note = "-1+1; \"quoted\""
            )
        )
        val csv = BackupSerializer.toCsv(listOf(habit), entries)
        assertTrue("CSV must start with UTF-8 BOM", csv.startsWith("\uFEFF"))
        val lines = csv.trim().lines()
        assertEquals(2, lines.size)
        assertTrue(lines[0].contains("Date;Habit;Category;Status"))

        // Formula injection prefixes neutralized with leading single quote
        assertEquals("'=SUM(A1:A5)", BackupSerializer.csvEscape("=SUM(A1:A5)"))
        assertEquals("'+cmd", BackupSerializer.csvEscape("+cmd"))
        assertEquals("'-1", BackupSerializer.csvEscape("-1"))
        assertEquals("'@work", BackupSerializer.csvEscape("@work"))
        assertTrue(lines[1].contains("'=SUM(A1:A5)"))
        assertTrue(lines[1].contains("'@work"))
        assertTrue(lines[1].contains("'+cmd|' /C calc'!A0"))
        assertTrue(lines[1].contains("\"'-1+1; \"\"quoted\"\"\""))
    }

    // -------------------------------------------------------------------------
    // 7. CIS Monday-first ISO week & GitHub Releases SemVer Comparator
    // -------------------------------------------------------------------------

    @Test
    fun logicalClock_startOfIsoWeekAlwaysMonday() {
        val mon = LocalDate.of(2026, 6, 15) // Monday
        val wed = LocalDate.of(2026, 6, 17) // Wednesday
        val sun = LocalDate.of(2026, 6, 21) // Sunday
        assertEquals(DayOfWeek.MONDAY, LogicalClock.startOfIsoWeek(mon).dayOfWeek)
        assertEquals(mon, LogicalClock.startOfIsoWeek(mon))
        assertEquals(mon, LogicalClock.startOfIsoWeek(wed))
        assertEquals(mon, LogicalClock.startOfIsoWeek(sun))
    }

    @Test
    fun versionComparator_handlesGitHubTags() {
        assertTrue(VersionComparator.isNewer("v1.2.0", "1.1.0"))
        assertTrue(VersionComparator.isNewer("v1.10.0", "1.2.0"))
        assertTrue(VersionComparator.isNewer("2.0.0", "v1.9.9"))
        assertFalse(VersionComparator.isNewer("v1.1.0", "1.1.0"))
        assertFalse(VersionComparator.isNewer("v1.0.9", "1.1.0"))
        assertTrue(VersionComparator.isNewer("v1.1.1-beta", "1.1.0"))
    }

    @Test
    fun releaseNotesFormatter_formatsCisDateAndStripsMarkdownHashes() {
        assertEquals("01.12.2026", formatCisReleaseDate("2026-12-01"))
        assertEquals("05.03.2026", formatCisReleaseDate("2026-03-05T14:22:00Z"))

        val md = "## HabitTrack v1.3.0\n### Что нового\n- Эффект стекла\n- Шрифт Montserrat\nОбычный текст"
        val blocks = parseReleaseMarkdown(md)
        assertEquals(5, blocks.size)
        assertEquals(ReleaseBlock.Heading("HabitTrack v1.3.0", 2), blocks[0])
        assertEquals(ReleaseBlock.Heading("Что нового", 3), blocks[1])
        assertEquals(ReleaseBlock.Bullet("Эффект стекла"), blocks[2])
        assertEquals(ReleaseBlock.Bullet("Шрифт Montserrat"), blocks[3])
        assertEquals(ReleaseBlock.Paragraph("Обычный текст"), blocks[4])
    }

    @Test
    fun timesPerWeek_emaAndCompletionRateAreDayOrderSymmetric() {
        val start = LocalDate.of(2026, 6, 1) // Monday
        val habit = Habit(
            id = 20L,
            name = "Gym 3x",
            scheduleType = ScheduleType.TIMES_PER_WEEK,
            scheduleParam = 3,
            createdEpochDay = start.toEpochDay()
        )
        fun makeEntries(offsets: List<Int>): List<HabitEntry> {
            val list = mutableListOf<HabitEntry>()
            for (w in 0 until 4) {
                for (o in offsets) {
                    val ep = start.plusWeeks(w.toLong()).plusDays(o.toLong()).toEpochDay()
                    list += HabitEntry(habitId = 20L, epochDay = ep, status = DayStatus.DONE, value = 1.0)
                }
            }
            return list
        }
        val endDay = start.plusDays(27) // Sunday of week 4 (28 days total)
        val monTueWed = StatsAggregator.computeHabitStats(habit, makeEntries(listOf(0, 1, 2)), emptyList(), endDay)
        val monWedFri = StatsAggregator.computeHabitStats(habit, makeEntries(listOf(0, 2, 4)), emptyList(), endDay)
        val friSatSun = StatsAggregator.computeHabitStats(habit, makeEntries(listOf(4, 5, 6)), emptyList(), endDay)

        assertEquals(monTueWed.habitScorePercent, monWedFri.habitScorePercent)
        assertEquals(monTueWed.habitScorePercent, friSatSun.habitScorePercent)
        assertEquals(100, monTueWed.rate30Days)
        assertEquals(100, friSatSun.rate30Days)
    }

    @Test
    fun statsAggregator_totalFrozenIncludesPausePeriodsAndRejectsExtremeDates() {
        val start = LocalDate.of(2026, 6, 1)
        val habit = Habit(id = 21L, name = "Read", createdEpochDay = start.toEpochDay())
        val pause = PausePeriod(
            id = 1L,
            habitId = 21L,
            startEpochDay = start.plusDays(2).toEpochDay(),
            endEpochDay = start.plusDays(5).toEpochDay(),
            reason = "Trip"
        )
        val stats = StatsAggregator.computeHabitStats(habit, emptyList(), listOf(pause), start.plusDays(10))
        assertEquals(4, stats.totalFrozen)

        // BackupSerializer drops out-of-range epochDay entries
        val badJson = """{"schemaVersion":1,"habits":[{"id":1,"name":"Test","createdEpochDay":20600}],"entries":[{"habitId":1,"epochDay":-10000000,"status":"DONE"}]}"""
        val restored = BackupSerializer.fromJson(badJson).getOrThrow()
        assertEquals(0, restored.entries.size)
        assertEquals("a b", BackupSerializer.csvEscape("a\rb"))
    }

    @Test
    fun backupSerializer_descriptionRoundTripAndV1Compatibility() {
        val longDesc = "x".repeat(250)
        val habit = Habit(
            id = 30L,
            name = "Stretch",
            description = "10 min mobility before sleep",
            createdEpochDay = 20600L
        )
        val json = BackupSerializer.toJson(
            BackupPayload(
                habits = listOf(habit),
                entries = emptyList(),
                pauses = emptyList(),
                skipReasons = emptyList()
            )
        )
        val restored = BackupSerializer.fromJson(json).getOrThrow()
        assertEquals(1, restored.habits.size)
        assertEquals("10 min mobility before sleep", restored.habits.first().description)

        val legacyV1 = """{"schemaVersion":1,"habits":[{"id":31,"name":"Legacy","createdEpochDay":20600},{"id":32,"name":"Long","description":"$longDesc","createdEpochDay":20600}]}"""
        val parsed = BackupSerializer.fromJson(legacyV1).getOrThrow()
        assertEquals("", parsed.habits[0].description)
        assertEquals(200, parsed.habits[1].description.length)
    }

    @Test
    fun statsAggregator_skipReasonTopDaysIdentifiesDominantWeekday() {
        val monday = LocalDate.of(2026, 6, 1) // DayOfWeek.MONDAY (index 0)
        val habit = Habit(id = 40L, name = "Run", createdEpochDay = monday.toEpochDay())
        val entries = listOf(
            HabitEntry(habitId = 40L, epochDay = monday.plusDays(4).toEpochDay(), status = DayStatus.MISSED, skipReason = "Устал"), // Fri = 4
            HabitEntry(habitId = 40L, epochDay = monday.plusDays(11).toEpochDay(), status = DayStatus.MISSED, skipReason = "Устал"), // Fri = 4
            HabitEntry(habitId = 40L, epochDay = monday.plusDays(2).toEpochDay(), status = DayStatus.MISSED, skipReason = "Устал"), // Wed = 2
            HabitEntry(habitId = 40L, epochDay = monday.plusDays(0).toEpochDay(), status = DayStatus.MISSED, skipReason = "Забыл") // Mon = 0
        )
        val stats = StatsAggregator.computeHabitStats(habit, entries, emptyList(), monday.plusDays(14))
        assertEquals(4, stats.skipReasonTopDays["Устал"])
        assertEquals(0, stats.skipReasonTopDays["Забыл"])
    }
}

