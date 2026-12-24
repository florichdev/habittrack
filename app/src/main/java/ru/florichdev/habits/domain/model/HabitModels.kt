package ru.florichdev.habits.domain.model

import java.time.LocalDate

enum class HabitType { BOOLEAN, NUMERIC }

enum class GoalType { AT_LEAST, AT_MOST }

enum class DayStatus { NONE, DONE, MIN_DONE, FROZEN, MISSED }

enum class ScheduleType { DAILY, WEEKDAYS, TIMES_PER_WEEK, EVERY_N_DAYS }

enum class TimeOfDay { MORNING, DAY, EVENING, ANYTIME }

enum class ThemeMode { SYSTEM, LIGHT, DARK, AMOLED }

enum class AppLanguage { SYSTEM, RU, EN }

enum class HomeViewMode { WEEK, YEAR_HEATMAP }

enum class AccentPreset { EMERALD, OCEAN, INDIGO, VIOLET, CORAL, AMBER, MINT, MONOCHROME }

enum class UiScale(val factor: Float) {
    COMPACT(0.90f),
    NORMAL(1.00f),
    LARGE(1.12f)
}

enum class CornerStyle(val cardDp: Int, val innerDp: Int, val bubbleDp: Int) {
    SHARP(16, 6, 10),
    EXPRESSIVE(24, 8, 12),
    PILL(30, 10, 15)
}

enum class CardDensity(val padDp: Int, val gapDp: Int) {
    COMPACT(14, 10),
    COMFORTABLE(18, 14),
    SPACIOUS(22, 18)
}

enum class AppIconStyle(val aliasSuffix: String) {
    EXPRESSIVE_2026(".LauncherExpressive"),
    LIQUID_GLASS(".LauncherLiquidGlass"),
    METAL(".LauncherMetal"),
    GOOGLE_QUAD(".LauncherGoogleQuad"),
    SUNSET(".LauncherSunset"),
    NEON_CYBER(".LauncherNeon"),
    VELVET_GOLD(".LauncherGold"),
    AMOLED(".LauncherAmoled")
}

data class Habit(
    val id: Long = 0L,
    val name: String,
    val description: String = "",
    val type: HabitType = HabitType.BOOLEAN,
    val goalType: GoalType = GoalType.AT_LEAST,
    val targetValue: Double = 1.0,
    val minTargetValue: Double? = null,
    val minGoalLabel: String = "",
    val stepValue: Double = 1.0,
    val unit: String = "",
    val scheduleType: ScheduleType = ScheduleType.DAILY,
    /**
     * - WEEKDAYS: bitmask Mon=1 (1<<0) .. Sun=64 (1<<6)
     * - TIMES_PER_WEEK: 1..7
     * - EVERY_N_DAYS: N >= 2
     * - DAILY: 127
     */
    val scheduleParam: Int = 127,
    val timeOfDay: TimeOfDay = TimeOfDay.ANYTIME,
    val category: String = "",
    val colorArgb: Long = 0xFF00BFA5L,
    val sortOrder: Int = 0,
    val archived: Boolean = false,
    val createdEpochDay: Long = LocalDate.now().toEpochDay(),
    val reminderHour: Int? = null,
    val reminderMinute: Int? = null,
    val progressionEnabled: Boolean = false,
    val progressionStep: Double = 1.0,
    val progressionThreshold: Int = 14,
    val progressionBaselineEpochDay: Long = LocalDate.now().toEpochDay()
)

data class HabitEntry(
    val id: Long = 0L,
    val habitId: Long,
    val epochDay: Long,
    val status: DayStatus = DayStatus.NONE,
    val value: Double = 0.0,
    val targetSnapshot: Double = 1.0,
    val minTargetSnapshot: Double? = null,
    val skipReason: String? = null,
    val note: String = ""
)

data class PausePeriod(
    val id: Long = 0L,
    val habitId: Long? = null, // null = global vacation/sick pause for all habits
    val startEpochDay: Long,
    val endEpochDay: Long,
    val reason: String = ""
)

data class StreakResult(
    val current: Int,
    val best: Int,
    val inWeeks: Boolean = false
)

data class ProgressionSuggestion(
    val habitId: Long,
    val habitName: String,
    val currentTarget: Double,
    val suggestedTarget: Double,
    val unit: String,
    val completedSinceBaseline: Int,
    val threshold: Int
)

data class HabitStats(
    val habitScorePercent: Int,
    val streak: StreakResult,
    val rate7Days: Int,
    val rate30Days: Int,
    val rate90Days: Int,
    val totalDone: Int,
    val totalMinDone: Int,
    val totalFrozen: Int,
    /** Completion ratio 0f..1f for Monday (index 0) .. Sunday (index 6) */
    val weekdayRates: List<Float>,
    val skipReasons: List<Pair<String, Int>>,
    val skipReasonTopDays: Map<String, Int> = emptyMap(),
    val progressionSuggestion: ProgressionSuggestion?
)

data class UserSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val amoledBlack: Boolean = false,
    val dynamicColor: Boolean = false,
    val accentPreset: AccentPreset = AccentPreset.EMERALD,
    val customAccentArgb: Long? = null,
    val glassIntensity: Float = 0.60f,
    val uiScale: UiScale = UiScale.NORMAL,
    val cornerStyle: CornerStyle = CornerStyle.EXPRESSIVE,
    val cardDensity: CardDensity = CardDensity.COMFORTABLE,
    val appIconStyle: AppIconStyle = AppIconStyle.EXPRESSIVE_2026,
    val language: AppLanguage = AppLanguage.SYSTEM,
    val dayCutoffHour: Int = 0,
    val homeViewMode: HomeViewMode = HomeViewMode.WEEK,
    val autoCheckUpdates: Boolean = false,
    val lastUpdateCheckEpochMs: Long = 0L,
    val lastBackupEpochDay: Long? = null,
    val safBackupTreeUri: String? = null,
    val lastSafBackupEpochDay: Long? = null
)

data class BackupPayload(
    val schemaVersion: Int = 1,
    val habits: List<Habit>,
    val entries: List<HabitEntry>,
    val pauses: List<PausePeriod>,
    val skipReasons: List<String>
)
