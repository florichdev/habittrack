package ru.florichdev.habits.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ru.florichdev.habits.data.update.GitHubReleaseInfo
import ru.florichdev.habits.data.update.UpdateCheckResult
import ru.florichdev.habits.domain.model.AppLanguage
import ru.florichdev.habits.domain.model.DayStatus
import ru.florichdev.habits.domain.model.GoalType
import ru.florichdev.habits.domain.model.Habit
import ru.florichdev.habits.domain.model.HabitType
import ru.florichdev.habits.domain.model.HomeViewMode
import ru.florichdev.habits.domain.model.ProgressionSuggestion
import ru.florichdev.habits.domain.model.TimeOfDay
import ru.florichdev.habits.ui.components.DayActionSheet
import ru.florichdev.habits.ui.components.ExpressiveCard
import ru.florichdev.habits.ui.components.ExpressiveGroupPos
import ru.florichdev.habits.ui.components.ExpressiveSectionHeader
import ru.florichdev.habits.ui.components.HabitDayBubble
import ru.florichdev.habits.ui.components.LiquidPillChip
import ru.florichdev.habits.ui.components.YearHeatmapView
import ru.florichdev.habits.ui.components.formatNumClean
import ru.florichdev.habits.ui.components.liquidGlassSurface
import ru.florichdev.habits.ui.i18n.LocalStrings
import ru.florichdev.habits.ui.i18n.timeOfDayLabel
import ru.florichdev.habits.ui.theme.LocalSemanticColors
import ru.florichdev.habits.ui.theme.LocalUiTokens
import ru.florichdev.habits.ui.util.DateFormatting
import ru.florichdev.habits.ui.viewmodel.HabitItemUi
import ru.florichdev.habits.ui.viewmodel.HabitsUiState
import java.time.LocalDate

@Composable
fun HomeScreen(
    state: HabitsUiState,
    updateState: UpdateCheckResult,
    onQuickTapDay: (Long, Long) -> Unit,
    onSetDayStatus: (Long, Long, DayStatus, Double?, String?, String?) -> Unit,
    onAddSkipReason: (String) -> Unit,
    onSelectCategory: (String?) -> Unit,
    onToggleViewMode: () -> Unit,
    onPreviousWeek: () -> Unit,
    onNextWeek: () -> Unit,
    onResetWeek: () -> Unit,
    onOpenDetail: (Long) -> Unit,
    onCreateHabit: () -> Unit,
    onCreateTemplate: (Int, Boolean) -> Unit,
    onAcceptProgression: (ProgressionSuggestion) -> Unit,
    onDismissProgression: (ProgressionSuggestion) -> Unit,
    onMoveHabit: (Long, List<Habit>, Int) -> Unit,
    onOpenReleaseDialog: (GitHubReleaseInfo) -> Unit
) {
    val strings = LocalStrings.current
    val tokens = LocalUiTokens.current
    val sem = LocalSemanticColors.current
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    var reorderMode by remember { mutableStateOf(false) }
    var sheetTarget by remember { mutableStateOf<Pair<HabitItemUi, Long>?>(null) }

    val filtered = remember(state.activeHabits, state.selectedCategory) {
        if (state.selectedCategory == null) state.activeHabits
        else state.activeHabits.filter { it.habit.category.equals(state.selectedCategory, ignoreCase = true) }
    }

    val grouped = remember(filtered) {
        TimeOfDay.entries.mapNotNull { tod ->
            val list = filtered.filter { it.habit.timeOfDay == tod }
            if (list.isEmpty()) null else tod to list
        }
    }

    // Strict ISO Mon..Sun week days
    val weekDays = remember(state.displayedWeekMonday) {
        (0L..6L).map { state.displayedWeekMonday.plusDays(it) }
    }
    val heroDateStr = remember(state.today, state.settings.language) {
        DateFormatting.formatHeroDate(state.today, state.settings.language)
    }
    val sysDateStr = remember(state.today) {
        DateFormatting.formatSystemShortDate(context, state.today)
    }
    val isEn = state.settings.language == AppLanguage.EN ||
        (state.settings.language == AppLanguage.SYSTEM && DateFormatting.activeLocale(state.settings.language).language == "en")

    Column(modifier = Modifier.fillMaxSize()) {
        if (state.activeHabits.isEmpty()) {
            EmptyHomeState(
                heroDate = heroDateStr,
                sysDate = sysDateStr,
                isEn = isEn,
                onCreateHabit = onCreateHabit,
                onCreateTemplate = onCreateTemplate
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 116.dp),
                verticalArrangement = Arrangement.spacedBy(tokens.itemGap)
            ) {
                // Hero Summary Card (matches iOS/PC Web App Liquid Glass hierarchy)
                item(key = "hero") {
                    ExpressiveCard(
                        containerColor = sem.cardSurface,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = strings.appTitle,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "$heroDateStr · $sysDateStr",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )

                        Spacer(Modifier.height(14.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LiquidPillChip(
                                text = strings.viewWeek,
                                selected = state.settings.homeViewMode == HomeViewMode.WEEK,
                                onClick = {
                                    if (state.settings.homeViewMode != HomeViewMode.WEEK) onToggleViewMode()
                                },
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                            )
                            LiquidPillChip(
                                text = strings.viewYear,
                                selected = state.settings.homeViewMode == HomeViewMode.YEAR_HEATMAP,
                                onClick = {
                                    if (state.settings.homeViewMode != HomeViewMode.YEAR_HEATMAP) onToggleViewMode()
                                },
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                            )
                            if (state.activeHabits.size > 1) {
                                LiquidPillChip(
                                    text = if (reorderMode) strings.reorderDone else strings.reorderMode,
                                    selected = reorderMode,
                                    onClick = { reorderMode = !reorderMode },
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }

                        Spacer(Modifier.height(16.dp))

                        val totalToday = state.globalStats.scheduledToday.coerceAtLeast(1)
                        val progress = (state.globalStats.doneToday.toFloat() / totalToday.toFloat()).coerceIn(0f, 1f)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.todayProgressLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = if (tokens.isDark) 0.20f else 0.14f))
                                    .padding(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = if (state.globalStats.bonusDoneToday > 0) {
                                        "${state.globalStats.doneToday} / ${state.globalStats.scheduledToday} (+${state.globalStats.bonusDoneToday})"
                                    } else {
                                        "${state.globalStats.doneToday} / ${state.globalStats.scheduledToday}"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                        Spacer(Modifier.height(9.dp))
                        LinearProgressIndicator(
                            progress = { progress },
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = sem.emptyCell,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(CircleShape)
                        )
                    }
                }

                // GitHub Release Update Banner
                if (updateState is UpdateCheckResult.UpdateAvailable) {
                    item(key = "update_banner") {
                        ExpressiveCard(
                            borderAccent = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.clickable { onOpenReleaseDialog(updateState.release) }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                    Text(
                                        text = "${strings.updateAvailableTitle}: ${updateState.release.tagName}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = strings.updateOpenGithub,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                // Category Filter Pills
                if (state.categories.isNotEmpty()) {
                    item(key = "categories") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LiquidPillChip(
                                text = strings.allCategories,
                                selected = state.selectedCategory == null,
                                onClick = { onSelectCategory(null) }
                            )
                            state.categories.forEach { cat ->
                                LiquidPillChip(
                                    text = cat,
                                    selected = state.selectedCategory == cat,
                                    onClick = { onSelectCategory(if (state.selectedCategory == cat) null else cat) }
                                )
                            }
                        }
                    }
                }

                // Smart Progression Suggestions
                items(state.suggestions, key = { "prog_${it.habitId}" }) { sug ->
                    ProgressionBannerCard(
                        suggestion = sug,
                        onAccept = { onAcceptProgression(sug) },
                        onDismiss = { onDismissProgression(sug) }
                    )
                }

                // CIS Monday–Sunday Calendar Week Navigator + Aligned Weekday Header
                if (state.settings.homeViewMode == HomeViewMode.WEEK) {
                    item(key = "week_nav") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(38.dp)
                                        .liquidGlassSurface(shape = CircleShape, baseColor = sem.cardSurface)
                                        .clickable(onClick = onPreviousWeek),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                        contentDescription = if (isEn) "Previous week" else "Предыдущая неделя",
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = DateFormatting.formatWeekRange(state.displayedWeekMonday, state.settings.language),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (state.weekOffset < 0) {
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primary.copy(alpha = if (tokens.isDark) 0.22f else 0.14f))
                                                .clickable(onClick = onResetWeek)
                                                .padding(horizontal = 11.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = strings.returnToday,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(38.dp)
                                        .alpha(if (state.weekOffset < 0) 1f else 0.38f)
                                        .liquidGlassSurface(shape = CircleShape, baseColor = sem.cardSurface)
                                        .clickable(enabled = state.weekOffset < 0, onClick = onNextWeek),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = if (isEn) "Next week" else "Следующая неделя",
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }

                            WeekDaysHeaderRow(days = weekDays, today = state.today)
                        }
                    }
                }

                // Subtle UX hint when nothing completed yet today
                if (state.globalStats.doneToday == 0) {
                    item(key = "hint") {
                        Text(
                            text = strings.homeHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 2.dp)
                        )
                    }
                }

                // Grouped by TimeOfDay
                grouped.forEach { (tod, itemsInGroup) ->
                    item(key = "hdr_${tod.name}") {
                        ExpressiveSectionHeader(text = strings.timeOfDayLabel(tod))
                    }

                    val groupHabits = itemsInGroup.map { it.habit }
                    items(itemsInGroup, key = { it.habit.id }) { item ->
                        HabitHomeCard(
                            item = item,
                            viewMode = state.settings.homeViewMode,
                            today = state.today,
                            pauses = state.pauses,
                            reorderMode = reorderMode,
                            onOpenDetail = { onOpenDetail(item.habit.id) },
                            onTapDay = { ep -> onQuickTapDay(item.habit.id, ep) },
                            onLongTapDay = { ep -> sheetTarget = item to ep },
                            onQuickNumericStep = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onQuickTapDay(item.habit.id, state.today.toEpochDay())
                            },
                            onMoveUp = { onMoveHabit(item.habit.id, groupHabits, -1) },
                            onMoveDown = { onMoveHabit(item.habit.id, groupHabits, +1) }
                        )
                    }
                }
            }
        }
    }

    // Long-tap Day Action BottomSheet
    sheetTarget?.let { (item, epochDay) ->
        val freshItem = state.activeHabits.firstOrNull { it.habit.id == item.habit.id } ?: item
        val entry = freshItem.entriesByDay[epochDay]
        val curStatus = freshItem.weekCells.firstOrNull { it.epochDay == epochDay }?.status
            ?: entry?.status ?: DayStatus.NONE

        DayActionSheet(
            habit = freshItem.habit,
            epochDay = epochDay,
            currentStatus = curStatus,
            entry = entry,
            skipReasons = state.skipReasons,
            language = state.settings.language,
            onDismiss = { sheetTarget = null },
            onAddSkipReason = onAddSkipReason,
            onApply = { status, customVal, reason, note ->
                onSetDayStatus(freshItem.habit.id, epochDay, status, customVal, reason, note)
            }
        )
    }
}

@Composable
private fun WeekDaysHeaderRow(days: List<LocalDate>, today: LocalDate) {
    val strings = LocalStrings.current
    val tokens = LocalUiTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = tokens.cardHorizontalPadding),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        days.forEach { d ->
            val isToday = d == today
            val isFuture = d.isAfter(today)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (isToday) MaterialTheme.colorScheme.primary.copy(alpha = if (tokens.isDark) 0.22f else 0.14f)
                        else Color.Transparent
                    )
                    .padding(vertical = 5.dp)
            ) {
                Text(
                    text = strings.weekdayShorts[d.dayOfWeek.value - 1],
                    style = MaterialTheme.typography.labelSmall,
                    color = when {
                        isToday -> MaterialTheme.colorScheme.primary
                        isFuture -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    fontWeight = if (isToday) FontWeight.ExtraBold else FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false
                )
                Spacer(Modifier.height(1.dp))
                Text(
                    text = d.dayOfMonth.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    color = when {
                        isToday -> MaterialTheme.colorScheme.primary
                        isFuture -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                        else -> MaterialTheme.colorScheme.onSurface
                    },
                    fontWeight = if (isToday) FontWeight.ExtraBold else FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
private fun HabitHomeCard(
    item: HabitItemUi,
    viewMode: HomeViewMode,
    today: LocalDate,
    pauses: List<ru.florichdev.habits.domain.model.PausePeriod>,
    reorderMode: Boolean,
    onOpenDetail: () -> Unit,
    onTapDay: (Long) -> Unit,
    onLongTapDay: (Long) -> Unit,
    onQuickNumericStep: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit
) {
    val strings = LocalStrings.current
    val tokens = LocalUiTokens.current
    val sem = LocalSemanticColors.current
    val accent = Color(item.habit.colorArgb)
    val todayEpoch = today.toEpochDay()

    ExpressiveCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(11.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
            Spacer(Modifier.width(12.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onOpenDetail)
                    .padding(end = 8.dp)
            ) {
                Text(
                    text = item.habit.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                val targetDesc = buildString {
                    if (item.habit.type == HabitType.NUMERIC) {
                        val prefix = if (item.habit.goalType == GoalType.AT_MOST) "${strings.limitPrefix} " else ""
                        append("${formatNumClean(item.todayValue)} / $prefix${formatNumClean(item.habit.targetValue)}")
                        if (item.habit.unit.isNotBlank()) append(" ${item.habit.unit}")
                        item.habit.minTargetValue?.let {
                            append(" · ${strings.minShort} ${formatNumClean(it)}")
                        }
                    } else {
                        if (item.habit.goalType == GoalType.AT_MOST) append("${strings.goalAtMost} · ")
                        val streakUnit = if (item.stats.streak.inWeeks) strings.weeksShort else strings.daysShort
                        append("${strings.streakCurrent}: ${item.stats.streak.current} $streakUnit")
                    }
                }
                Text(
                    text = targetDesc,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (reorderMode) {
                val isEnOrder = strings.appTitle == "HabitTrack"
                IconButton(onClick = onMoveUp, modifier = Modifier.minimumInteractiveComponentSize().size(40.dp)) {
                    Icon(
                        Icons.Rounded.KeyboardArrowUp,
                        contentDescription = if (isEnOrder) "Move up" else "Переместить вверх"
                    )
                }
                IconButton(onClick = onMoveDown, modifier = Modifier.minimumInteractiveComponentSize().size(40.dp)) {
                    Icon(
                        Icons.Rounded.KeyboardArrowDown,
                        contentDescription = if (isEnOrder) "Move down" else "Переместить вниз"
                    )
                }
            } else {
                if (item.habit.type == HabitType.NUMERIC) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(accent.copy(alpha = if (tokens.isDark) 0.22f else 0.15f))
                            .clickable(onClick = onQuickNumericStep)
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "+${formatNumClean(item.habit.stepValue)}",
                            color = accent,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Spacer(Modifier.width(7.dp))
                }
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(sem.emptyCell)
                        .clickable(onClick = onOpenDetail)
                        .padding(horizontal = 11.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "${item.stats.habitScorePercent}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = accent,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        if (viewMode == HomeViewMode.WEEK) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                item.weekCells.forEach { cell ->
                    val numStr = if (item.habit.type == HabitType.NUMERIC && cell.value > 0.0) {
                        formatNumClean(cell.value)
                    } else null
                    HabitDayBubble(
                        status = cell.status,
                        accentColor = accent,
                        isScheduled = cell.scheduled,
                        isToday = cell.epochDay == todayEpoch,
                        isFuture = cell.isFuture,
                        modifier = Modifier.weight(1f),
                        numericText = numStr,
                        onTap = { onTapDay(cell.epochDay) },
                        onLongTap = { onLongTapDay(cell.epochDay) }
                    )
                }
            }
        } else {
            YearHeatmapView(
                habit = item.habit,
                entriesByDay = item.entriesByDay,
                pauses = pauses,
                today = today,
                weeksCount = 32
            )
        }
    }
}

@Composable
private fun ProgressionBannerCard(
    suggestion: ProgressionSuggestion,
    onAccept: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    ExpressiveCard(borderAccent = MaterialTheme.colorScheme.primary) {
        Text(
            text = "${strings.progressionBannerTitle} · ${suggestion.habitName}",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.height(5.dp))
        Text(
            text = "${suggestion.completedSinceBaseline}× → ${formatNumClean(suggestion.currentTarget)} → ${formatNumClean(suggestion.suggestedTarget)} ${suggestion.unit}".trim(),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = onAccept,
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text(strings.progressionAccept, fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = onDismiss,
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(strings.progressionDismiss, color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

@Composable
private fun EmptyHomeState(
    heroDate: String,
    sysDate: String,
    isEn: Boolean,
    onCreateHabit: () -> Unit,
    onCreateTemplate: (Int, Boolean) -> Unit
) {
    val strings = LocalStrings.current
    val sem = LocalSemanticColors.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 22.dp, bottom = 116.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = strings.appTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "$heroDate · $sysDate",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(20.dp))
                ExpressiveCard(
                    containerColor = sem.cardSurface,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = strings.emptyTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = strings.emptySubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(18.dp))
                    Button(
                        onClick = onCreateHabit,
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(strings.addHabit, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item {
            ExpressiveSectionHeader(
                text = strings.quickTemplates,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Universal open-source examples
        val labels = if (isEn) {
            listOf(
                "Drink water (2000 ml / min 1000)",
                "Read a book (20 min / min 5)",
                "Outdoor walk (30 min / min 10)",
                "No added sugar (Limit / Quit)"
            )
        } else {
            listOf(
                "Пить воду (2000 мл / мин. 1000)",
                "Чтение книги (20 мин / мин. 5)",
                "Прогулка на воздухе (30 мин / мин. 10)",
                "Без сладкого (Лимит / Отказ)"
            )
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                labels.forEachIndexed { idx, lbl ->
                    val pos = when {
                        labels.size == 1 -> ExpressiveGroupPos.SINGLE
                        idx == 0 -> ExpressiveGroupPos.TOP
                        idx == labels.lastIndex -> ExpressiveGroupPos.BOTTOM
                        else -> ExpressiveGroupPos.MIDDLE
                    }
                    ExpressiveCard(
                        position = pos,
                        modifier = Modifier.clickable { onCreateTemplate(idx, isEn) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = lbl,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f).padding(end = 12.dp)
                            )
                            FilledTonalButton(
                                onClick = { onCreateTemplate(idx, isEn) },
                                shape = CircleShape,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                Text("+", fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }
            }
        }
    }
}
