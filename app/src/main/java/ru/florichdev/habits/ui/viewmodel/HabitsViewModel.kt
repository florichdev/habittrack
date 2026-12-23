package ru.florichdev.habits.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.florichdev.habits.BuildConfig
import ru.florichdev.habits.data.prefs.SettingsStore
import ru.florichdev.habits.data.repository.HabitRepository
import ru.florichdev.habits.data.update.GitHubUpdateChecker
import ru.florichdev.habits.data.update.UpdateCheckResult
import ru.florichdev.habits.domain.logic.LogicalClock
import ru.florichdev.habits.domain.logic.ScheduleEvaluator
import ru.florichdev.habits.domain.logic.StatsAggregator
import ru.florichdev.habits.domain.model.AccentPreset
import ru.florichdev.habits.domain.model.AppIconStyle
import ru.florichdev.habits.domain.model.AppLanguage
import ru.florichdev.habits.domain.model.CardDensity
import ru.florichdev.habits.domain.model.CornerStyle
import ru.florichdev.habits.domain.model.DayStatus
import ru.florichdev.habits.domain.model.GoalType
import ru.florichdev.habits.domain.model.Habit
import ru.florichdev.habits.domain.model.HabitEntry
import ru.florichdev.habits.domain.model.HabitStats
import ru.florichdev.habits.domain.model.HabitType
import ru.florichdev.habits.domain.model.HomeViewMode
import ru.florichdev.habits.domain.model.PausePeriod
import ru.florichdev.habits.domain.model.ProgressionSuggestion
import ru.florichdev.habits.domain.model.ScheduleType
import ru.florichdev.habits.domain.model.ThemeMode
import ru.florichdev.habits.domain.model.TimeOfDay
import ru.florichdev.habits.domain.model.UiScale
import ru.florichdev.habits.domain.model.UserSettings
import java.time.LocalDate
import kotlin.math.roundToInt

data class DayCellUi(
    val epochDay: Long,
    val date: LocalDate,
    val status: DayStatus,
    val value: Double,
    val scheduled: Boolean,
    val isFuture: Boolean,
    val entry: HabitEntry?
)

data class HabitItemUi(
    val habit: Habit,
    val stats: HabitStats,
    val weekCells: List<DayCellUi>,
    val entriesByDay: Map<Long, HabitEntry>,
    val todayStatus: DayStatus,
    val todayValue: Double
)

data class GlobalStatsUi(
    val avgScore: Int,
    val activeCount: Int,
    val doneToday: Int,
    val scheduledToday: Int,
    val bonusDoneToday: Int = 0,
    val rate7: Int,
    val rate30: Int,
    val rate90: Int,
    val weekdayRates: List<Float>,
    val topSkipReasons: List<Pair<String, Int>>,
    val skipReasonTopDays: Map<String, Int> = emptyMap()
)

data class HabitsUiState(
    val today: LocalDate = LocalDate.now(),
    val displayedWeekMonday: LocalDate = LogicalClock.startOfIsoWeek(LocalDate.now()),
    val weekOffset: Int = 0,
    val settings: UserSettings = UserSettings(),
    val activeHabits: List<HabitItemUi> = emptyList(),
    val archivedHabits: List<Habit> = emptyList(),
    val pauses: List<PausePeriod> = emptyList(),
    val skipReasons: List<String> = emptyList(),
    val categories: List<String> = emptyList(),
    val selectedCategory: String? = null,
    val suggestions: List<ProgressionSuggestion> = emptyList(),
    val globalStats: GlobalStatsUi = GlobalStatsUi(0, 0, 0, 0, 0, 0, 0, 0, List(7) { 0f }, emptyList()),
    val isLoaded: Boolean = false
)

class HabitsViewModel(
    private val repo: HabitRepository,
    private val settingsStore: SettingsStore
) : ViewModel() {

    private val selectedCategoryFlow = MutableStateFlow<String?>(null)
    private val weekOffsetFlow = MutableStateFlow(0)
    private val refreshTickFlow = MutableStateFlow(0)
    private val liveGlassOverrideFlow = MutableStateFlow<Float?>(null)

    private val _updateState = MutableStateFlow<UpdateCheckResult>(UpdateCheckResult.Idle)
    val updateState: StateFlow<UpdateCheckResult> = _updateState.asStateFlow()

    init {
        if (BuildConfig.ENABLE_UPDATER) {
            viewModelScope.launch {
                val s = settingsStore.settingsFlow.first()
                val now = System.currentTimeMillis()
                if (s.autoCheckUpdates && (now - s.lastUpdateCheckEpochMs) >= 86_400_000L) {
                    checkForUpdates(silent = true)
                }
            }
        }
    }

    private val dataStateFlow: StateFlow<HabitsUiState> = combine(
        repo.habitsFlow,
        repo.entriesFlow,
        repo.pausesFlow,
        repo.skipReasonsFlow,
        settingsStore.settingsFlow,
        selectedCategoryFlow,
        weekOffsetFlow,
        refreshTickFlow
    ) { arr ->
        @Suppress("UNCHECKED_CAST")
        val allHabits = arr[0] as List<Habit>
        @Suppress("UNCHECKED_CAST")
        val allEntries = arr[1] as List<HabitEntry>
        @Suppress("UNCHECKED_CAST")
        val pauses = arr[2] as List<PausePeriod>
        @Suppress("UNCHECKED_CAST")
        val skipReasons = arr[3] as List<String>
        val settings = arr[4] as UserSettings
        val selectedCat = arr[5] as String?
        val weekOffset = (arr[6] as Int).coerceAtMost(0)

        val today = LogicalClock.logicalToday(settings.dayCutoffHour)
        val todayEpoch = today.toEpochDay()
        // CIS & ISO standard: strictly Monday .. Sunday!
        val weekMonday = LogicalClock.startOfIsoWeek(today).plusWeeks(weekOffset.toLong())
        val weekDays = (0L..6L).map { weekMonday.plusDays(it) }

        val entriesByHabit = allEntries.groupBy { it.habitId }
        val activeRaw = allHabits.filter { !it.archived }
        val archivedRaw = allHabits.filter { it.archived }

        val activeItems = activeRaw.map { h ->
            val hEntries = entriesByHabit[h.id].orEmpty()
            val byDay = hEntries.associateBy { it.epochDay }
            val stats = StatsAggregator.computeHabitStats(h, hEntries, pauses, today)
            val weekCells = weekDays.map { d ->
                val ep = d.toEpochDay()
                val e = byDay[ep]
                DayCellUi(
                    epochDay = ep,
                    date = d,
                    status = ScheduleEvaluator.resolveDayStatus(h, ep, e, pauses),
                    value = e?.value ?: 0.0,
                    scheduled = ScheduleEvaluator.isScheduledOn(h, d),
                    isFuture = ep > todayEpoch,
                    entry = e
                )
            }
            val todayEntry = byDay[todayEpoch]
            val todayStatus = ScheduleEvaluator.resolveDayStatus(h, todayEpoch, todayEntry, pauses)
            HabitItemUi(
                habit = h,
                stats = stats,
                weekCells = weekCells,
                entriesByDay = byDay,
                todayStatus = todayStatus,
                todayValue = todayEntry?.value ?: 0.0
            )
        }

        val categories = activeRaw
            .map { it.category.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .sorted()

        val validSelectedCat = selectedCat?.takeIf { it in categories }
        val suggestions = activeItems.mapNotNull { it.stats.progressionSuggestion }

        val avgScore = if (activeItems.isEmpty()) 0 else {
            activeItems.map { it.stats.habitScorePercent }.average().roundToInt()
        }
        val scheduledToday = activeItems.count { ScheduleEvaluator.isScheduledOn(it.habit, today) }
        val doneToday = activeItems.count {
            ScheduleEvaluator.isScheduledOn(it.habit, today) &&
                (it.todayStatus == DayStatus.DONE || it.todayStatus == DayStatus.MIN_DONE)
        }
        val bonusDoneToday = activeItems.count {
            !ScheduleEvaluator.isScheduledOn(it.habit, today) &&
                (it.todayStatus == DayStatus.DONE || it.todayStatus == DayStatus.MIN_DONE)
        }
        val avg7 = if (activeItems.isEmpty()) 0 else activeItems.map { it.stats.rate7Days }.average().roundToInt()
        val avg30 = if (activeItems.isEmpty()) 0 else activeItems.map { it.stats.rate30Days }.average().roundToInt()
        val avg90 = if (activeItems.isEmpty()) 0 else activeItems.map { it.stats.rate90Days }.average().roundToInt()

        val globalWeekdays = (0..6).map { wd ->
            if (activeItems.isEmpty()) 0f
            else activeItems.map { it.stats.weekdayRates[wd] }.average().toFloat()
        }

        val globalReasons = mutableMapOf<String, Int>()
        val globalReasonDays = mutableMapOf<String, IntArray>()
        activeItems.forEach { item ->
            item.stats.skipReasons.forEach { (r, c) ->
                globalReasons[r] = (globalReasons[r] ?: 0) + c
            }
            item.entriesByDay.values.forEach { e ->
                val r = e.skipReason?.trim()
                if (!r.isNullOrEmpty()) {
                    val arr = globalReasonDays.getOrPut(r) { IntArray(7) }
                    val wd = LocalDate.ofEpochDay(e.epochDay).dayOfWeek.value - 1
                    arr[wd]++
                }
            }
        }
        val topGlobalReasons = globalReasons.entries.sortedByDescending { it.value }.map { it.key to it.value }
        val topGlobalReasonDays = globalReasonDays.mapValues { (_, arr) ->
            arr.indices.maxByOrNull { arr[it] } ?: 0
        }

        HabitsUiState(
            today = today,
            displayedWeekMonday = weekMonday,
            weekOffset = weekOffset,
            settings = settings,
            activeHabits = activeItems,
            archivedHabits = archivedRaw,
            pauses = pauses,
            skipReasons = skipReasons,
            categories = categories,
            selectedCategory = validSelectedCat,
            suggestions = suggestions,
            globalStats = GlobalStatsUi(
                avgScore = avgScore,
                activeCount = activeItems.size,
                doneToday = doneToday,
                scheduledToday = scheduledToday,
                bonusDoneToday = bonusDoneToday,
                rate7 = avg7,
                rate30 = avg30,
                rate90 = avg90,
                weekdayRates = globalWeekdays,
                topSkipReasons = topGlobalReasons,
                skipReasonTopDays = topGlobalReasonDays
            ),
            isLoaded = true
        )
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HabitsUiState())

    val uiState: StateFlow<HabitsUiState> = combine(
        dataStateFlow,
        liveGlassOverrideFlow
    ) { state, liveGlass ->
        if (liveGlass != null) state.copy(settings = state.settings.copy(glassIntensity = liveGlass)) else state
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HabitsUiState())

    fun refreshToday() { refreshTickFlow.value += 1 }

    fun previousWeek() { weekOffsetFlow.value -= 1 }

    fun nextWeek() {
        if (weekOffsetFlow.value < 0) weekOffsetFlow.value += 1
    }

    fun resetToCurrentWeek() { weekOffsetFlow.value = 0 }

    fun selectCategory(cat: String?) { selectedCategoryFlow.value = cat }

    fun toggleViewMode() = viewModelScope.launch {
        val next = if (uiState.value.settings.homeViewMode == HomeViewMode.WEEK) {
            HomeViewMode.YEAR_HEATMAP
        } else {
            HomeViewMode.WEEK
        }
        settingsStore.setHomeViewMode(next)
    }

    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { settingsStore.setThemeMode(mode) }
    fun setAmoledBlack(enabled: Boolean) = viewModelScope.launch { settingsStore.setAmoledBlack(enabled) }
    fun setDynamicColor(enabled: Boolean) = viewModelScope.launch { settingsStore.setDynamicColor(enabled) }
    fun setAccentPreset(preset: AccentPreset) = viewModelScope.launch { settingsStore.setAccentPreset(preset) }
    fun setCustomAccent(argb: Long?) = viewModelScope.launch { settingsStore.setCustomAccentArgb(argb) }
    fun previewGlassIntensity(intensity: Float) {
        liveGlassOverrideFlow.value = intensity.coerceIn(0f, 1f)
    }

    fun commitGlassIntensity(intensity: Float) {
        val clamped = intensity.coerceIn(0f, 1f)
        liveGlassOverrideFlow.value = clamped
        viewModelScope.launch {
            settingsStore.setGlassIntensity(clamped)
            liveGlassOverrideFlow.value = null
        }
    }

    fun setGlassIntensity(intensity: Float) = commitGlassIntensity(intensity)
    fun setUiScale(scale: UiScale) = viewModelScope.launch { settingsStore.setUiScale(scale) }
    fun setCornerStyle(style: CornerStyle) = viewModelScope.launch { settingsStore.setCornerStyle(style) }
    fun setCardDensity(density: CardDensity) = viewModelScope.launch { settingsStore.setCardDensity(density) }
    fun setAppIconStyle(style: AppIconStyle) = viewModelScope.launch { settingsStore.setAppIconStyle(style) }
    suspend fun setAppIconStyleImmediate(style: AppIconStyle) { settingsStore.setAppIconStyle(style) }
    fun setLanguage(lang: AppLanguage) = viewModelScope.launch { settingsStore.setLanguage(lang) }
    fun setDayCutoff(hour: Int) = viewModelScope.launch { settingsStore.setDayCutoffHour(hour) }
    fun setAutoCheckUpdates(enabled: Boolean) = viewModelScope.launch { settingsStore.setAutoCheckUpdates(enabled) }

    fun checkForUpdates(silent: Boolean = false) = viewModelScope.launch {
        if (!BuildConfig.ENABLE_UPDATER) return@launch
        if (!silent) _updateState.value = UpdateCheckResult.Checking
        val result = GitHubUpdateChecker.checkLatestRelease()
        if (result !is UpdateCheckResult.Error) {
            settingsStore.setLastUpdateCheckEpochMs(System.currentTimeMillis())
        }
        if (silent && result !is UpdateCheckResult.UpdateAvailable) {
            _updateState.value = UpdateCheckResult.Idle
        } else {
            _updateState.value = result
        }
    }

    fun quickTapDay(habitId: Long, epochDay: Long) = viewModelScope.launch {
        if (epochDay <= uiState.value.today.toEpochDay()) {
            repo.quickTapDay(habitId, epochDay)
        }
    }

    fun setDayStatus(
        habitId: Long,
        epochDay: Long,
        status: DayStatus,
        customValue: Double? = null,
        skipReason: String? = null,
        note: String? = null
    ) = viewModelScope.launch {
        repo.setDayStatus(habitId, epochDay, status, customValue, skipReason, note)
    }

    fun saveHabit(habit: Habit) = viewModelScope.launch { repo.saveHabit(habit) }
    fun setArchived(habitId: Long, archived: Boolean) = viewModelScope.launch { repo.setArchived(habitId, archived) }
    fun deleteHabit(habitId: Long) = viewModelScope.launch { repo.deleteHabit(habitId) }

    fun moveHabit(habitId: Long, groupList: List<Habit>, direction: Int) = viewModelScope.launch {
        val idx = groupList.indexOfFirst { it.id == habitId }
        val targetIdx = idx + direction
        if (idx >= 0 && targetIdx in groupList.indices) {
            repo.swapSortOrder(groupList[idx], groupList[targetIdx])
        }
    }

    fun acceptProgression(suggestion: ProgressionSuggestion) = viewModelScope.launch {
        repo.acceptProgression(
            habitId = suggestion.habitId,
            newTarget = suggestion.suggestedTarget,
            todayEpochDay = uiState.value.today.toEpochDay()
        )
    }

    fun dismissProgression(suggestion: ProgressionSuggestion) = viewModelScope.launch {
        repo.dismissProgression(
            habitId = suggestion.habitId,
            todayEpochDay = uiState.value.today.toEpochDay()
        )
    }

    fun addPause(habitId: Long?, startEpochDay: Long, endEpochDay: Long, reason: String) = viewModelScope.launch {
        repo.addPause(habitId, startEpochDay, endEpochDay, reason)
    }

    fun deletePause(pauseId: Long) = viewModelScope.launch { repo.deletePause(pauseId) }
    fun addSkipReason(label: String) = viewModelScope.launch { repo.addSkipReason(label) }

    /**
     * Universal open-source starter examples (no personal exercise defaults).
     */
    fun createStarterTemplate(templateIdx: Int, isEn: Boolean) = viewModelScope.launch {
        val todayEp = uiState.value.today.toEpochDay()
        val habit = when (templateIdx) {
            0 -> Habit(
                name = if (isEn) "Drink water" else "Пить воду",
                type = HabitType.NUMERIC,
                goalType = GoalType.AT_LEAST,
                targetValue = 2000.0,
                minTargetValue = 1000.0,
                stepValue = 250.0,
                unit = if (isEn) "ml" else "мл",
                scheduleType = ScheduleType.DAILY,
                timeOfDay = TimeOfDay.DAY,
                category = if (isEn) "Health" else "Здоровье",
                colorArgb = 0xFF0EA5E9L,
                createdEpochDay = todayEp,
                progressionBaselineEpochDay = todayEp
            )
            1 -> Habit(
                name = if (isEn) "Read a book" else "Чтение книги",
                type = HabitType.NUMERIC,
                goalType = GoalType.AT_LEAST,
                targetValue = 20.0,
                minTargetValue = 5.0,
                stepValue = 5.0,
                unit = if (isEn) "min" else "мин",
                scheduleType = ScheduleType.DAILY,
                timeOfDay = TimeOfDay.EVENING,
                category = if (isEn) "Study" else "Учёба",
                colorArgb = 0xFFA855F7L,
                createdEpochDay = todayEp,
                progressionEnabled = true,
                progressionStep = 5.0,
                progressionThreshold = 14,
                progressionBaselineEpochDay = todayEp
            )
            2 -> Habit(
                name = if (isEn) "Outdoor walk" else "Прогулка на воздухе",
                type = HabitType.NUMERIC,
                goalType = GoalType.AT_LEAST,
                targetValue = 30.0,
                minTargetValue = 10.0,
                stepValue = 10.0,
                unit = if (isEn) "min" else "мин",
                scheduleType = ScheduleType.DAILY,
                timeOfDay = TimeOfDay.ANYTIME,
                category = if (isEn) "Health" else "Здоровье",
                colorArgb = 0xFF00BFA5L,
                createdEpochDay = todayEp,
                progressionBaselineEpochDay = todayEp
            )
            else -> Habit(
                name = if (isEn) "No added sugar" else "Без сладкого",
                type = HabitType.BOOLEAN,
                goalType = GoalType.AT_MOST,
                targetValue = 1.0,
                minGoalLabel = if (isEn) "Only 1 small treat" else "Максимум 1 долька",
                scheduleType = ScheduleType.DAILY,
                timeOfDay = TimeOfDay.ANYTIME,
                category = if (isEn) "Quit" else "Отказ",
                colorArgb = 0xFFEC4899L,
                createdEpochDay = todayEp,
                progressionBaselineEpochDay = todayEp
            )
        }
        repo.saveHabit(habit)
    }

    suspend fun exportJson(): String = repo.exportJson()
    suspend fun exportCsv(): String = repo.exportCsv()
    suspend fun importJson(raw: String): Result<Int> = repo.importJson(raw)
    suspend fun mergeJson(raw: String): Result<Int> = repo.mergeJson(raw)

    fun markBackupDone() = viewModelScope.launch {
        settingsStore.setLastBackupEpochDay(uiState.value.today.toEpochDay())
    }

    fun setSafBackupTreeUri(uri: String?) = viewModelScope.launch {
        settingsStore.setSafBackupTreeUri(uri)
    }

    suspend fun runSafBackupNow(context: android.content.Context): Result<String> {
        val uri = uiState.value.settings.safBackupTreeUri
            ?: return Result.failure(IllegalStateException("No SAF folder selected"))
        val today = uiState.value.today
        val json = repo.exportJson()
        val res = ru.florichdev.habits.data.backup.SafBackupManager.writeAutoBackup(context, uri, json, today)
        if (res.isSuccess) {
            settingsStore.setLastSafBackupEpochDay(today.toEpochDay())
        }
        return res
    }

    fun runSafAutoBackupIfDue(context: android.content.Context) = viewModelScope.launch {
        val s = settingsStore.settingsFlow.first()
        val uri = s.safBackupTreeUri ?: return@launch
        val today = LogicalClock.logicalToday(s.dayCutoffHour)
        val todayEp = today.toEpochDay()
        val last = s.lastSafBackupEpochDay ?: 0L
        if (todayEp - last < 7L) return@launch
        if (repo.getActiveHabits().isEmpty()) return@launch
        val json = repo.exportJson()
        val res = ru.florichdev.habits.data.backup.SafBackupManager.writeAutoBackup(context, uri, json, today)
        if (res.isSuccess) {
            settingsStore.setLastSafBackupEpochDay(todayEp)
        }
    }

    class Factory(
        private val repo: HabitRepository,
        private val settingsStore: SettingsStore
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HabitsViewModel(repo, settingsStore) as T
        }
    }
}
