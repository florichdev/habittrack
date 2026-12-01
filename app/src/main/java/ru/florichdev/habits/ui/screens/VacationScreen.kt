package ru.florichdev.habits.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ru.florichdev.habits.ui.components.ExpressiveCard
import ru.florichdev.habits.ui.i18n.LocalStrings
import ru.florichdev.habits.ui.theme.LocalSemanticColors
import ru.florichdev.habits.ui.theme.LocalUiTokens
import ru.florichdev.habits.ui.util.DateFormatting
import ru.florichdev.habits.ui.viewmodel.HabitsUiState
import java.time.LocalDate

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VacationScreen(
    state: HabitsUiState,
    onAddPause: (habitId: Long?, startEpochDay: Long, endEpochDay: Long, reason: String) -> Unit,
    onDeletePause: (Long) -> Unit
) {
    val strings = LocalStrings.current
    val sem = LocalSemanticColors.current
    val tokens = LocalUiTokens.current
    val context = LocalContext.current

    var selectedHabitId by remember { mutableStateOf<Long?>(null) }
    var startOffsetDays by remember { mutableIntStateOf(0) }
    var durationDays by remember { mutableIntStateOf(7) }
    var reason by remember { mutableStateOf("") }

    val startDate = state.today.plusDays(startOffsetDays.toLong())
    val endDate = startDate.plusDays((durationDays - 1).coerceAtLeast(0).toLong())
    val startFmt = DateFormatting.formatSystemShortDate(context, startDate)
    val endFmt = DateFormatting.formatSystemShortDate(context, endDate)

    val habitNames = remember(state.activeHabits, state.archivedHabits) {
        (state.activeHabits.map { it.habit } + state.archivedHabits).associate { it.id to it.name }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(tokens.itemGap)
    ) {
        item {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(strings.vacationTitle, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = strings.vacationSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }

        item {
            ExpressiveCard {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = selectedHabitId == null,
                        onClick = { selectedHabitId = null },
                        label = { Text(strings.allHabitsScope) }
                    )
                    state.activeHabits.forEach { item ->
                        FilterChip(
                            selected = selectedHabitId == item.habit.id,
                            onClick = { selectedHabitId = item.habit.id },
                            label = { Text(item.habit.name) }
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("${strings.pauseStart}: $startFmt", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = { startOffsetDays -= 1 }, shape = CircleShape) { Text("-1") }
                        OutlinedButton(onClick = { startOffsetDays = 0 }, shape = CircleShape) { Text("0") }
                        OutlinedButton(onClick = { startOffsetDays += 1 }, shape = CircleShape) { Text("+1") }
                    }
                }

                Spacer(Modifier.height(8.dp))
                Text(
                    text = "${strings.pauseDays}: $durationDays ${strings.daysShort} ($startFmt – $endFmt)",
                    style = MaterialTheme.typography.bodySmall,
                    color = sem.frozen,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(1, 3, 5, 7, 14, 21).forEach { d ->
                        FilterChip(
                            selected = durationDays == d,
                            onClick = { durationDays = d },
                            label = { Text("$d ${strings.daysShort}") }
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it.take(60) },
                    label = { Text(strings.pauseReason) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        onAddPause(
                            selectedHabitId,
                            startDate.toEpochDay(),
                            endDate.toEpochDay(),
                            reason.trim().ifEmpty { strings.statusFrozen }
                        )
                        reason = ""
                    },
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(strings.addPause, fontWeight = FontWeight.Bold)
                }
            }
        }

        if (state.pauses.isEmpty()) {
            item {
                Text(
                    text = strings.noPauses,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp, start = 6.dp)
                )
            }
        } else {
            items(state.pauses, key = { it.id }) { p ->
                val sStr = DateFormatting.formatSystemShortDate(context, LocalDate.ofEpochDay(p.startEpochDay))
                val eStr = DateFormatting.formatSystemShortDate(context, LocalDate.ofEpochDay(p.endEpochDay))
                val scopeLabel = p.habitId?.let { habitNames[it] ?: "#$it" } ?: strings.allHabitsScope

                ExpressiveCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "$scopeLabel · ${p.reason}",
                                style = MaterialTheme.typography.titleMedium,
                                color = sem.frozen
                            )
                            Text(
                                text = "$sStr – $eStr",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onDeletePause(p.id) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = strings.delete, tint = sem.missed)
                        }
                    }
                }
            }
        }
    }
}
