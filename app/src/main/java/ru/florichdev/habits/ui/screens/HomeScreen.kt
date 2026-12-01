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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import ru.florichdev.habits.ui.components.YearHeatmapView
import ru.florichdev.habits.ui.components.formatNumClean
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
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(tokens.itemGap)
            ) {
                // Expressive Hero Summary Card (TikTokYou / Material 3 Expressive)
                item(key = "hero") {
                    ExpressiveCard(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.appTitle,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = "$heroDateStr · $sysDateStr",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (state.activeHabits.size > 1) {
                                    FilterChip(
                                        selected = reorderMode,
                                        onClick = { reorderMode = !reorderMode },
                                        label = {
                                            Text(
                                                if (reorderMode) strings.reorderDone else strings.reorderMode,
                                                fontSize = 12.sp,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    )
                                }
                                FilterChip(
                                    selected = state.settings.homeViewMode == HomeViewMode.YEAR_HEATMAP,
                                    onClick = onToggleViewMode,
                                    label = {
                                        Text(
                                            if (state.settings.homeViewMode == HomeViewMode.WEEK) strings.viewYear else strings.viewWeek,
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                )
                            }
                        }

                        Spacer(Modifier.height(14.dp))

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
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = "${state.globalStats.doneToday} / ${state.globalStats.scheduledToday}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { progress },
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(CircleShape)
                        )
                    }
                }

                // GitHub Release Update Banner (github flavor only)
                if (updateState is UpdateCheckResult.UpdateAvailable) {
                    item(key = "update_banner") {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(tokens.cardRadius))
                                .clickable { onOpenReleaseDialog(updateState.release) },
                            shape = RoundedCornerShape(tokens.cardRadius),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${strings.updateAvailableTitle}: ${updateState.release.tagName}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = strings.updateOpenGithub,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }

                // Category Filter Chips
                if (state.categories.isNotEmpty()) {
                    item(key = "categories") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = state.selectedCategory == null,
                                onClick = { onSelectCategory(null) },
                                label = { Text(strings.allCategories) }
                            )
                            state.categories.forEach { cat ->
                                FilterChip(
                                    selected = state.selectedCategory == cat,
                                    onClick = { onSelectCategory(if (state.selectedCategory == cat) null else cat) },
                                    label = { Text(cat) }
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
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                IconButton(onClick = onPreviousWeek, modifier = Modifier.size(34.dp)) {
                                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = null)
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = DateFormatting.formatWeekRange(state.displayedWeekMonday, state.settings.language),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (state.weekOffset < 0) {
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            modifier = Modifier.clickable(onClick = onResetWeek)
                                        ) {
                                            Text(
                                                text = strings.returnToday,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                                IconButton(
                                    onClick = onNextWeek,
                                    enabled = state.weekOffset < 0,
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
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
                                .padding(horizontal = 8.dp)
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
            .padding(horizontal = tokens.cardPadding),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        days.forEach { d ->
            val isToday = d == today
            val isFuture = d.isAfter(today)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(tokens.bubbleSize)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isToday) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                    .padding(vertical = 3.dp)
            ) {
                Text(
                    text = strings.weekdayShorts[d.dayOfWeek.value - 1],
                    style = MaterialTheme.typography.labelSmall,
                    color = when {
                        isToday -> MaterialTheme.colorScheme.onPrimaryContainer
                        isFuture -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    fontWeight = if (isToday) FontWeight.ExtraBold else FontWeight.SemiBold
                )
                Text(
                    text = d.dayOfMonth.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    color = when {
                        isToday -> MaterialTheme.colorScheme.onPrimaryContainer
                        isFuture -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        else -> MaterialTheme.colorScheme.onSurface
                    },
                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium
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
    val accent = Color(item.habit.colorArgb)
    val todayEpoch = today.toEpochDay()

    ExpressiveCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
            Spacer(Modifier.width(12.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onOpenDetail)
            ) {
                Text(
                    text = item.habit.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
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
                IconButton(onClick = onMoveUp, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = null)
                }
                IconButton(onClick = onMoveDown, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null)
                }
            } else {
                if (item.habit.type == HabitType.NUMERIC) {
                    Surface(
                        shape = CircleShape,
                        color = accent.copy(alpha = 0.18f),
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(onClick = onQuickNumericStep)
                    ) {
                        Text(
                            text = "+${formatNumClean(item.habit.stepValue)}",
                            color = accent,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onOpenDetail)
                ) {
                    Text(
                        text = "${item.stats.habitScorePercent}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = accent,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        if (viewMode == HomeViewMode.WEEK) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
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
    ExpressiveCard(containerColor = MaterialTheme.colorScheme.primaryContainer) {
        Text(
            text = "${strings.progressionBannerTitle} · ${suggestion.habitName}",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "${suggestion.completedSinceBaseline}× → ${formatNumClean(suggestion.currentTarget)} → ${formatNumClean(suggestion.suggestedTarget)} ${suggestion.unit}".trim(),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onAccept,
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text(strings.progressionAccept, fontWeight = FontWeight.Bold)
            }
            TextButton(onClick = onDismiss) {
                Text(strings.progressionDismiss, color = MaterialTheme.colorScheme.onPrimaryContainer)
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
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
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
                ExpressiveCard(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh) {
                    Text(
                        text = strings.emptyTitle,
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = strings.emptySubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(16.dp))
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
            Spacer(Modifier.height(4.dp))
            ExpressiveSectionHeader(
                text = strings.quickTemplates,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Universal open-source examples (NO push-ups!)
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
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                labels.forEachIndexed { idx, lbl ->
                    val pos = when {
                        labels.size == 1 -> ExpressiveGroupPos.SINGLE
                        idx == 0 -> ExpressiveGroupPos.TOP
                        idx == labels.lastIndex -> ExpressiveGroupPos.BOTTOM
                        else -> ExpressiveGroupPos.MIDDLE
                    }
                    ExpressiveCard(position = pos, padding = 14.dp) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onCreateTemplate(idx, isEn) },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = lbl,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.weight(1f)
                            )
                            FilledTonalButton(
                                onClick = { onCreateTemplate(idx, isEn) },
                                shape = CircleShape,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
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
