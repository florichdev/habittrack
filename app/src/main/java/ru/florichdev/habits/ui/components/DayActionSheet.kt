package ru.florichdev.habits.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import ru.florichdev.habits.domain.model.AppLanguage
import ru.florichdev.habits.domain.model.DayStatus
import ru.florichdev.habits.domain.model.Habit
import ru.florichdev.habits.domain.model.HabitEntry
import ru.florichdev.habits.domain.model.HabitType
import ru.florichdev.habits.ui.i18n.LocalStrings
import ru.florichdev.habits.ui.i18n.translateDefaultSkipReason
import ru.florichdev.habits.ui.theme.LocalSemanticColors
import ru.florichdev.habits.ui.util.DateFormatting
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DayActionSheet(
    habit: Habit,
    epochDay: Long,
    currentStatus: DayStatus,
    entry: HabitEntry?,
    skipReasons: List<String>,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onAddSkipReason: (String) -> Unit,
    onApply: (status: DayStatus, customValue: Double?, skipReason: String?, note: String) -> Unit
) {
    val strings = LocalStrings.current
    val sem = LocalSemanticColors.current
    val context = LocalContext.current
    val date = remember(epochDay) { LocalDate.ofEpochDay(epochDay) }
    val dateStr = remember(epochDay, language) {
        "${DateFormatting.formatHeroDate(date, language)} · ${DateFormatting.formatSystemShortDate(context, date)}"
    }

    var selectedStatus by remember(habit.id, epochDay) { mutableStateOf(currentStatus) }
    var valueText by remember(habit.id, epochDay) {
        mutableStateOf(
            if (entry != null && entry.value > 0.0) formatNumClean(entry.value) else ""
        )
    }
    var selectedReason by remember(habit.id, epochDay) { mutableStateOf(entry?.skipReason) }
    var customReasonText by remember { mutableStateOf("") }
    var noteText by remember(habit.id, epochDay) { mutableStateOf(entry?.note ?: "") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 10.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = habit.name,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = dateStr,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(onClick = {
                    onApply(DayStatus.NONE, 0.0, null, "")
                    onDismiss()
                }) {
                    Text(strings.statusClear, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            // 4 core day states
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LiquidPillChip(
                    text = strings.statusDone,
                    selected = selectedStatus == DayStatus.DONE,
                    onClick = {
                        selectedStatus = DayStatus.DONE
                        selectedReason = null
                        if (habit.type == HabitType.NUMERIC) {
                            valueText = formatNumClean(entry?.targetSnapshot ?: habit.targetValue)
                        }
                    }
                )
                val effMin = entry?.minTargetSnapshot ?: habit.minTargetValue
                val suffix = habit.minGoalLabel.takeIf { it.isNotBlank() }?.let { " ($it)" }
                    ?: effMin?.let { " (${formatNumClean(it)})" }
                    ?: ""
                LiquidPillChip(
                    text = "${strings.statusMin}$suffix",
                    selected = selectedStatus == DayStatus.MIN_DONE,
                    selectedColor = sem.minDone,
                    onClick = {
                        selectedStatus = DayStatus.MIN_DONE
                        selectedReason = null
                        if (habit.type == HabitType.NUMERIC && effMin != null) {
                            valueText = formatNumClean(effMin)
                        }
                    }
                )
                LiquidPillChip(
                    text = strings.statusFrozen,
                    selected = selectedStatus == DayStatus.FROZEN,
                    selectedColor = sem.frozen,
                    onClick = {
                        selectedStatus = DayStatus.FROZEN
                        selectedReason = null
                    }
                )
                LiquidPillChip(
                    text = strings.statusMissed,
                    selected = selectedStatus == DayStatus.MISSED,
                    selectedColor = sem.missed,
                    onClick = { selectedStatus = DayStatus.MISSED }
                )
            }

            // Numeric input & quick step buttons
            if (habit.type == HabitType.NUMERIC) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val cur = valueText.replace(',', '.').toDoubleOrNull() ?: 0.0
                            val next = (cur - habit.stepValue).coerceAtLeast(0.0)
                            valueText = formatNumClean(next)
                        },
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Text("-${formatNumClean(habit.stepValue)}", fontWeight = FontWeight.Bold)
                    }
                    OutlinedTextField(
                        value = valueText,
                        onValueChange = { s -> valueText = s.filter { it.isDigit() || it == '.' || it == ',' } },
                        label = { Text("${strings.valueLabel}${if (habit.unit.isNotBlank()) " (${habit.unit})" else ""}") },
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = {
                            val cur = valueText.replace(',', '.').toDoubleOrNull() ?: 0.0
                            valueText = formatNumClean(cur + habit.stepValue)
                        },
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Text("+${formatNumClean(habit.stepValue)}", fontWeight = FontWeight.Bold)
                    }
                }
            }

            // 1-tap skip reasons
            Text(
                text = strings.skipReasonTitle,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                skipReasons.forEach { reason ->
                    LiquidPillChip(
                        text = strings.translateDefaultSkipReason(reason),
                        selected = selectedReason == reason,
                        selectedColor = sem.missed,
                        onClick = {
                            if (selectedReason == reason) {
                                selectedReason = null
                            } else {
                                selectedReason = reason
                                if (selectedStatus != DayStatus.FROZEN) selectedStatus = DayStatus.MISSED
                            }
                        }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = customReasonText,
                    onValueChange = { customReasonText = it.take(50) },
                    label = { Text(strings.addCustomReason) },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    enabled = customReasonText.trim().isNotEmpty(),
                    shape = CircleShape,
                    onClick = {
                        val r = customReasonText.trim()
                        onAddSkipReason(r)
                        selectedReason = r
                        if (selectedStatus != DayStatus.FROZEN) selectedStatus = DayStatus.MISSED
                        customReasonText = ""
                    }
                ) {
                    Text("+", fontWeight = FontWeight.ExtraBold)
                }
            }

            OutlinedTextField(
                value = noteText,
                onValueChange = { noteText = it.take(300) },
                label = { Text(strings.noteLabel) },
                maxLines = 3,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss) { Text(strings.cancel) }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = {
                        val parsedVal = if (habit.type == HabitType.NUMERIC) {
                            valueText.replace(',', '.').toDoubleOrNull()
                        } else null
                        onApply(selectedStatus, parsedVal, selectedReason, noteText.trim())
                        onDismiss()
                    },
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 22.dp, vertical = 10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text(strings.save, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
