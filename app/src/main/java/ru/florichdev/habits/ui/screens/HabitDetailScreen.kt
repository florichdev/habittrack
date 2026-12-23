package ru.florichdev.habits.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.florichdev.habits.domain.logic.ScheduleEvaluator
import ru.florichdev.habits.domain.model.AppLanguage
import ru.florichdev.habits.domain.model.DayStatus
import ru.florichdev.habits.domain.model.PausePeriod
import ru.florichdev.habits.ui.components.DayActionSheet
import ru.florichdev.habits.ui.components.ExpressiveCard
import ru.florichdev.habits.ui.components.MetricPill
import ru.florichdev.habits.ui.components.WeekdayBarChart
import ru.florichdev.habits.ui.components.YearHeatmapView
import ru.florichdev.habits.ui.components.liquidGlassSurface
import ru.florichdev.habits.ui.i18n.LocalStrings
import ru.florichdev.habits.ui.i18n.translateDefaultSkipReason
import ru.florichdev.habits.ui.theme.LocalSemanticColors
import ru.florichdev.habits.ui.theme.LocalUiTokens
import ru.florichdev.habits.ui.theme.contrastingOnColor
import ru.florichdev.habits.ui.util.DateFormatting
import ru.florichdev.habits.ui.viewmodel.HabitItemUi
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun HabitDetailScreen(
    item: HabitItemUi,
    today: LocalDate,
    pauses: List<PausePeriod>,
    skipReasons: List<String>,
    language: AppLanguage,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onArchive: () -> Unit,
    onDelete: () -> Unit,
    onSetDayStatus: (Long, DayStatus, Double?, String?, String?) -> Unit,
    onAddSkipReason: (String) -> Unit
) {
    val strings = LocalStrings.current
    val sem = LocalSemanticColors.current
    val tokens = LocalUiTokens.current
    val accent = Color(item.habit.colorArgb)
    val streakUnit = if (item.stats.streak.inWeeks) strings.weeksShort else strings.daysShort

    var displayedMonth by remember { mutableStateOf(YearMonth.from(today)) }
    var editingEpochDay by remember { mutableStateOf<Long?>(null) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(40.dp)
                    .liquidGlassSurface(shape = CircleShape, baseColor = sem.cardSurface)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = if (strings.appTitle == "HabitTrack") "Back" else "Назад",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = item.habit.name,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f).padding(horizontal = 4.dp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(40.dp)
                    .liquidGlassSurface(shape = CircleShape, baseColor = sem.cardSurface)
                    .clickable(onClick = onEdit),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Rounded.Edit,
                    contentDescription = strings.editHabit,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(40.dp)
                    .liquidGlassSurface(shape = CircleShape, baseColor = sem.cardSurface)
                    .clickable { showDeleteDialog = true },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Rounded.Delete,
                    contentDescription = strings.delete,
                    tint = sem.missed,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 44.dp),
            verticalArrangement = Arrangement.spacedBy(tokens.itemGap)
        ) {
            if (item.habit.description.isNotBlank()) {
                ExpressiveCard {
                    Text(
                        text = item.habit.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricPill(
                    label = strings.strengthLabel,
                    value = "${item.stats.habitScorePercent}%",
                    valueColor = accent,
                    modifier = Modifier.weight(1f)
                )
                MetricPill(
                    label = strings.streakCurrent,
                    value = "${item.stats.streak.current} $streakUnit",
                    modifier = Modifier.weight(1f)
                )
                MetricPill(
                    label = strings.streakBest,
                    value = "${item.stats.streak.best} $streakUnit",
                    modifier = Modifier.weight(1f)
                )
            }

            Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricPill(label = strings.rate7, value = "${item.stats.rate7Days}%", modifier = Modifier.weight(1f))
                MetricPill(label = strings.rate30, value = "${item.stats.rate30Days}%", modifier = Modifier.weight(1f))
                MetricPill(label = strings.rate90, value = "${item.stats.rate90Days}%", modifier = Modifier.weight(1f))
            }

            Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricPill(label = strings.totalDone, value = "${item.stats.totalDone}", valueColor = sem.done, modifier = Modifier.weight(1f))
                MetricPill(label = strings.totalMin, value = "${item.stats.totalMinDone}", valueColor = sem.minDone, modifier = Modifier.weight(1f))
                MetricPill(label = strings.totalFrozen, value = "${item.stats.totalFrozen}", valueColor = sem.frozen, modifier = Modifier.weight(1f))
            }

            // Interactive Monthly Calendar (Strictly Mon .. Sun)
            ExpressiveCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = { displayedMonth = displayedMonth.minusMonths(1) }) {
                        Icon(
                            Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = if (strings.appTitle == "HabitTrack") "Previous month" else "Предыдущий месяц",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = "${strings.monthNames[displayedMonth.monthValue - 1]} ${displayedMonth.year}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    IconButton(onClick = { displayedMonth = displayedMonth.plusMonths(1) }) {
                        Icon(
                            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = if (strings.appTitle == "HabitTrack") "Next month" else "Следующий месяц",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth()) {
                    strings.weekdayShorts.forEach { wd ->
                        Text(
                            text = wd,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))

                val firstDay = displayedMonth.atDay(1)
                val leadBlanks = firstDay.dayOfWeek.value - 1
                val daysInMonth = displayedMonth.lengthOfMonth()
                val totalCells = leadBlanks + daysInMonth
                val rows = (totalCells + 6) / 7
                val todayEp = today.toEpochDay()

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (r in 0 until rows) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            for (c in 0..6) {
                                val cellIdx = r * 7 + c
                                val dayNum = cellIdx - leadBlanks + 1
                                if (dayNum in 1..daysInMonth) {
                                    val date = displayedMonth.atDay(dayNum)
                                    val ep = date.toEpochDay()
                                    val st = ScheduleEvaluator.resolveDayStatus(item.habit, ep, item.entriesByDay[ep], pauses)
                                    val bg = when (st) {
                                        DayStatus.DONE -> accent
                                        DayStatus.MIN_DONE -> sem.minDone.copy(alpha = 0.28f)
                                        DayStatus.FROZEN -> sem.frozen.copy(alpha = 0.25f)
                                        DayStatus.MISSED -> sem.missed.copy(alpha = 0.22f)
                                        DayStatus.NONE -> sem.emptyCell
                                    }
                                    val txtColor = when (st) {
                                        DayStatus.DONE -> contrastingOnColor(accent)
                                        DayStatus.MIN_DONE -> sem.minDone
                                        DayStatus.FROZEN -> sem.frozen
                                        DayStatus.MISSED -> sem.missed
                                        else -> MaterialTheme.colorScheme.onSurface
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(38.dp)
                                            .clip(RoundedCornerShape(tokens.bubbleRadius))
                                            .background(if (ep > todayEp) bg.copy(alpha = 0.35f) else bg)
                                            .border(
                                                width = if (ep == todayEp) 2.dp else 0.dp,
                                                color = if (ep == todayEp) accent else Color.Transparent,
                                                shape = RoundedCornerShape(tokens.bubbleRadius)
                                            )
                                            .clickable(enabled = ep <= todayEp) { editingEpochDay = ep },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = dayNum.toString(),
                                            fontSize = (12f * tokens.scale).sp,
                                            fontWeight = if (st == DayStatus.DONE || ep == todayEp) FontWeight.Bold else FontWeight.SemiBold,
                                            color = if (ep > todayEp) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f) else txtColor
                                        )
                                    }
                                } else {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }

            ExpressiveCard {
                Text(
                    strings.viewYear,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(12.dp))
                YearHeatmapView(
                    habit = item.habit,
                    entriesByDay = item.entriesByDay,
                    pauses = pauses,
                    today = today,
                    weeksCount = 52
                )
            }

            ExpressiveCard {
                Text(
                    strings.weekdayChartTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(14.dp))
                WeekdayBarChart(rates = item.stats.weekdayRates, accentColor = accent)
            }

            ExpressiveCard {
                Text(
                    strings.skipReasonsChartTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(10.dp))
                if (item.stats.skipReasons.isEmpty()) {
                    Text(
                        text = strings.noSkipReasons,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    item.stats.skipReasons.forEach { (reason, count) ->
                        val topWd = item.stats.skipReasonTopDays[reason]?.let { strings.weekdayShorts.getOrNull(it) }
                        val isEnDetail = strings.appTitle == "HabitTrack"
                        val wdSuffix = if (topWd != null && count >= 2) {
                            if (isEnDetail) " · mostly $topWd" else " · чаще $topWd"
                        } else ""
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 5.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "${strings.translateDefaultSkipReason(reason)}$wdSuffix",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f).padding(end = 8.dp)
                            )
                            Text(
                                text = "${count}×",
                                style = MaterialTheme.typography.labelLarge,
                                color = sem.missed,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Recent Notes & Skip Log (last 10 non-empty entries)
            val recentLogs = remember(item.entriesByDay) {
                item.entriesByDay.values
                    .filter { it.note.isNotBlank() || !it.skipReason.isNullOrBlank() }
                    .sortedByDescending { it.epochDay }
                    .take(10)
            }
            if (recentLogs.isNotEmpty()) {
                val context = LocalContext.current
                val isEnLog = strings.appTitle == "HabitTrack"
                ExpressiveCard {
                    Text(
                        text = if (isEnLog) "Recent notes & skip log" else "Последние заметки и причины",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(10.dp))
                    recentLogs.forEach { entry ->
                        val dStr = DateFormatting.formatSystemShortDate(context, LocalDate.ofEpochDay(entry.epochDay))
                        val reasonStr = entry.skipReason?.let { strings.translateDefaultSkipReason(it) }
                        Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                            Text(
                                text = buildString {
                                    append(dStr)
                                    if (!reasonStr.isNullOrBlank()) append(" · $reasonStr")
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = if (!reasonStr.isNullOrBlank()) sem.missed else MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            if (entry.note.isNotBlank()) {
                                Text(
                                    text = entry.note,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = onArchive,
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text(strings.archive, fontWeight = FontWeight.SemiBold)
            }
        }
    }

    editingEpochDay?.let { ep ->
        val entry = item.entriesByDay[ep]
        val status = ScheduleEvaluator.resolveDayStatus(item.habit, ep, entry, pauses)
        DayActionSheet(
            habit = item.habit,
            epochDay = ep,
            currentStatus = status,
            entry = entry,
            skipReasons = skipReasons,
            language = language,
            onDismiss = { editingEpochDay = null },
            onAddSkipReason = onAddSkipReason,
            onApply = { st, customVal, reason, note ->
                onSetDayStatus(ep, st, customVal, reason, note)
            }
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            shape = RoundedCornerShape(28.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurface,
            title = { Text(strings.confirmDeleteTitle) },
            text = { Text(strings.confirmDeleteMsg) },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteDialog = false
                    onDelete()
                }) {
                    Text(strings.delete, color = sem.missed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text(strings.cancel) }
            }
        )
    }
}
