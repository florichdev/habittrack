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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import ru.florichdev.habits.ui.components.LiquidPillChip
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
    var startDate by remember(state.today) { mutableStateOf(state.today) }
    var endDate by remember(state.today) { mutableStateOf(state.today.plusDays(6)) }
    var reason by remember { mutableStateOf("") }
    var pendingDeletePauseId by remember { mutableStateOf<Long?>(null) }

    val durationDays = (endDate.toEpochDay() - startDate.toEpochDay() + 1L).toInt().coerceAtLeast(1)
    val startFmt = DateFormatting.formatSystemShortDate(context, startDate)
    val endFmt = DateFormatting.formatSystemShortDate(context, endDate)

    fun openDatePicker(initial: LocalDate, minDate: LocalDate? = null, onPicked: (LocalDate) -> Unit) {
        val dlg = android.app.DatePickerDialog(
            context,
            { _, y, m, d -> onPicked(LocalDate.of(y, m + 1, d)) },
            initial.year,
            initial.monthValue - 1,
            initial.dayOfMonth
        )
        if (minDate != null) {
            val minMillis = minDate.atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
            dlg.datePicker.minDate = minMillis
        }
        dlg.show()
    }

    val habitNames = remember(state.activeHabits, state.archivedHabits) {
        (state.activeHabits.map { it.habit } + state.archivedHabits).associate { it.id to it.name }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 116.dp),
        verticalArrangement = Arrangement.spacedBy(tokens.itemGap)
    ) {
        item {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    strings.vacationTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(6.dp))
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
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LiquidPillChip(
                        text = strings.allHabitsScope,
                        selected = selectedHabitId == null,
                        onClick = { selectedHabitId = null }
                    )
                    state.activeHabits.forEach { item ->
                        LiquidPillChip(
                            text = item.habit.name,
                            selected = selectedHabitId == item.habit.id,
                            onClick = { selectedHabitId = item.habit.id }
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val isEnDate = strings.appTitle == "HabitTrack"
                    OutlinedButton(
                        onClick = {
                            openDatePicker(startDate) { picked ->
                                val prevDur = (endDate.toEpochDay() - startDate.toEpochDay()).coerceAtLeast(0L)
                                startDate = picked
                                endDate = picked.plusDays(prevDur)
                            }
                        },
                        shape = CircleShape,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("${strings.pauseStart}: $startFmt", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            openDatePicker(endDate, minDate = startDate) { picked ->
                                endDate = if (picked.isBefore(startDate)) startDate else picked
                            }
                        },
                        shape = CircleShape,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("${if (isEnDate) "End" else "Конец"}: $endFmt", maxLines = 1)
                    }
                }

                Spacer(Modifier.height(12.dp))
                Text(
                    text = "${strings.pauseDays}: $durationDays ${strings.daysShort} ($startFmt – $endFmt)",
                    style = MaterialTheme.typography.bodySmall,
                    color = sem.frozen,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(10.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(1, 3, 5, 7, 14, 21).forEach { d ->
                        LiquidPillChip(
                            text = "$d ${strings.daysShort}",
                            selected = durationDays == d,
                            onClick = { endDate = startDate.plusDays((d - 1).toLong()) },
                            contentPadding = PaddingValues(horizontal = 13.dp, vertical = 8.dp)
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it.take(60) },
                    label = { Text(strings.pauseReason) },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(16.dp))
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
                    modifier = Modifier.fillMaxWidth().height(48.dp)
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
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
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
                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                            Text(
                                text = "$scopeLabel · ${p.reason}",
                                style = MaterialTheme.typography.titleMedium,
                                color = sem.frozen
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = "$sStr – $eStr",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { pendingDeletePauseId = p.id }) {
                            Icon(Icons.Rounded.Delete, contentDescription = strings.delete, tint = sem.missed)
                        }
                    }
                }
            }
        }
    }

    pendingDeletePauseId?.let { id ->
        val isEn = strings.appTitle == "HabitTrack"
        AlertDialog(
            onDismissRequest = { pendingDeletePauseId = null },
            shape = RoundedCornerShape(28.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurface,
            title = { Text(if (isEn) "Delete pause?" else "Удалить паузу?") },
            text = {
                Text(
                    if (isEn) "Days in this period will no longer be frozen."
                    else "Дни этого периода перестанут быть замороженными."
                )
            },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = {
                    pendingDeletePauseId = null
                    onDeletePause(id)
                }) {
                    Text(strings.delete, color = sem.missed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { pendingDeletePauseId = null }) {
                    Text(strings.cancel)
                }
            }
        )
    }
}
