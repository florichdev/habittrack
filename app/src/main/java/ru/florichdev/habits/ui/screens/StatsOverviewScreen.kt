package ru.florichdev.habits.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ru.florichdev.habits.ui.components.ExpressiveCard
import ru.florichdev.habits.ui.components.MetricPill
import ru.florichdev.habits.ui.components.WeekdayBarChart
import ru.florichdev.habits.ui.i18n.LocalStrings
import ru.florichdev.habits.ui.i18n.translateDefaultSkipReason
import ru.florichdev.habits.ui.theme.LocalSemanticColors
import ru.florichdev.habits.ui.theme.LocalUiTokens
import ru.florichdev.habits.ui.viewmodel.HabitsUiState

@Composable
fun StatsOverviewScreen(
    state: HabitsUiState,
    onOpenHabitDetail: (Long) -> Unit
) {
    val strings = LocalStrings.current
    val sem = LocalSemanticColors.current
    val tokens = LocalUiTokens.current
    val g = state.globalStats

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 116.dp),
        verticalArrangement = Arrangement.spacedBy(tokens.itemGap)
    ) {
        item {
            Text(
                text = strings.overallOverview,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
            )
        }

        item {
            Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricPill(
                    label = strings.avgStrength,
                    value = "${g.avgScore}%",
                    valueColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                MetricPill(
                    label = strings.completedToday,
                    value = "${g.doneToday}/${g.scheduledToday}",
                    modifier = Modifier.weight(1f)
                )
                MetricPill(
                    label = strings.activeHabitsCount,
                    value = "${g.activeCount}",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricPill(label = strings.rate7, value = "${g.rate7}%", modifier = Modifier.weight(1f))
                MetricPill(label = strings.rate30, value = "${g.rate30}%", modifier = Modifier.weight(1f))
                MetricPill(label = strings.rate90, value = "${g.rate90}%", modifier = Modifier.weight(1f))
            }
        }

        item {
            ExpressiveCard {
                Text(
                    strings.weekdayChartTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(16.dp))
                WeekdayBarChart(rates = g.weekdayRates, accentColor = MaterialTheme.colorScheme.primary)
            }
        }

        item {
            ExpressiveCard {
                Text(
                    strings.skipReasonsChartTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(10.dp))
                if (g.topSkipReasons.isEmpty()) {
                    Text(
                        text = strings.noSkipReasons,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    g.topSkipReasons.take(6).forEach { (reason, cnt) ->
                        val topWd = g.skipReasonTopDays[reason]?.let { strings.weekdayShorts.getOrNull(it) }
                        val isEnStats = strings.appTitle == "HabitTrack"
                        val wdSuffix = if (topWd != null && cnt >= 2) {
                            if (isEnStats) " · mostly $topWd" else " · чаще $topWd"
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
                                "${cnt}×",
                                style = MaterialTheme.typography.labelLarge,
                                color = sem.missed,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        val ranked = state.activeHabits.sortedByDescending { it.stats.habitScorePercent }
        items(ranked, key = { it.habit.id }) { item ->
            val accent = Color(item.habit.colorArgb)
            val unit = if (item.stats.streak.inWeeks) strings.weeksShort else strings.daysShort
            ExpressiveCard(modifier = Modifier.clickable { onOpenHabitDetail(item.habit.id) }) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Box(modifier = Modifier.size(11.dp).clip(CircleShape).background(accent))
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = item.habit.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(end = 10.dp)
                    )
                    Text(
                        text = "${item.stats.habitScorePercent}% · ${item.stats.streak.current} $unit",
                        style = MaterialTheme.typography.labelLarge,
                        color = accent,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Spacer(Modifier.height(12.dp))
                LinearProgressIndicator(
                    progress = { item.stats.habitScorePercent / 100f },
                    color = accent,
                    trackColor = sem.emptyCell,
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape)
                )
            }
        }
    }
}
