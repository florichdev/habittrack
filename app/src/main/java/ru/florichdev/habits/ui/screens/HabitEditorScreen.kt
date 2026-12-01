package ru.florichdev.habits.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ru.florichdev.habits.domain.logic.ScheduleEvaluator
import ru.florichdev.habits.domain.model.GoalType
import ru.florichdev.habits.domain.model.Habit
import ru.florichdev.habits.domain.model.HabitType
import ru.florichdev.habits.domain.model.ScheduleType
import ru.florichdev.habits.domain.model.TimeOfDay
import ru.florichdev.habits.ui.components.ColorPickerDialog
import ru.florichdev.habits.ui.components.ExpressiveCard
import ru.florichdev.habits.ui.components.ExpressiveGroupPos
import ru.florichdev.habits.ui.components.argbToHex6
import ru.florichdev.habits.ui.components.formatNumClean
import ru.florichdev.habits.ui.i18n.LocalStrings
import ru.florichdev.habits.ui.i18n.goalLabel
import ru.florichdev.habits.ui.i18n.scheduleLabel
import ru.florichdev.habits.ui.i18n.timeOfDayLabel
import ru.florichdev.habits.ui.theme.HabitPaletteColors
import ru.florichdev.habits.ui.theme.contrastingOnColor
import java.time.LocalDate

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HabitEditorScreen(
    initialHabit: Habit?,
    today: LocalDate,
    onRequestNotificationPermission: () -> Unit,
    onBack: () -> Unit,
    onSave: (Habit) -> Unit
) {
    val strings = LocalStrings.current
    val isEdit = initialHabit != null

    var name by remember { mutableStateOf(initialHabit?.name ?: "") }
    var type by remember { mutableStateOf(initialHabit?.type ?: HabitType.BOOLEAN) }
    var goalType by remember { mutableStateOf(initialHabit?.goalType ?: GoalType.AT_LEAST) }
    var targetText by remember { mutableStateOf(formatNumClean(initialHabit?.targetValue ?: 10.0)) }
    var minTargetText by remember { mutableStateOf(initialHabit?.minTargetValue?.let { formatNumClean(it) } ?: "") }
    var minGoalLabel by remember { mutableStateOf(initialHabit?.minGoalLabel ?: "") }
    var stepText by remember { mutableStateOf(formatNumClean(initialHabit?.stepValue ?: 1.0)) }
    var unit by remember { mutableStateOf(initialHabit?.unit ?: "") }
    var scheduleType by remember { mutableStateOf(initialHabit?.scheduleType ?: ScheduleType.DAILY) }
    var weekdayMask by remember {
        mutableIntStateOf(
            if (initialHabit?.scheduleType == ScheduleType.WEEKDAYS) initialHabit.scheduleParam else 127
        )
    }
    var timesPerWeek by remember {
        mutableIntStateOf(
            if (initialHabit?.scheduleType == ScheduleType.TIMES_PER_WEEK) initialHabit.scheduleParam else 3
        )
    }
    var everyNDays by remember {
        mutableIntStateOf(
            if (initialHabit?.scheduleType == ScheduleType.EVERY_N_DAYS) initialHabit.scheduleParam else 2
        )
    }
    var timeOfDay by remember { mutableStateOf(initialHabit?.timeOfDay ?: TimeOfDay.ANYTIME) }
    var category by remember { mutableStateOf(initialHabit?.category ?: "") }
    var colorArgb by remember { mutableLongStateOf(initialHabit?.colorArgb ?: HabitPaletteColors.first()) }
    var showColorPicker by remember { mutableStateOf(false) }

    var progEnabled by remember { mutableStateOf(initialHabit?.progressionEnabled ?: false) }
    var progStepText by remember { mutableStateOf(formatNumClean(initialHabit?.progressionStep ?: 2.0)) }
    var progThresholdText by remember { mutableStateOf((initialHabit?.progressionThreshold ?: 14).toString()) }

    var reminderEnabled by remember { mutableStateOf(initialHabit?.reminderHour != null) }
    var reminderHourText by remember { mutableStateOf((initialHabit?.reminderHour ?: 20).toString()) }
    var reminderMinuteText by remember { mutableStateOf((initialHabit?.reminderMinute ?: 0).toString().padStart(2, '0')) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
            }
            Text(
                text = if (isEdit) strings.editHabit else strings.addHabit,
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f)
            )
            Button(
                enabled = name.trim().isNotEmpty(),
                shape = CircleShape,
                onClick = {
                    val parsedTarget = if (type == HabitType.NUMERIC) {
                        (targetText.replace(',', '.').toDoubleOrNull() ?: 1.0).coerceAtLeast(0.0)
                    } else 1.0
                    val parsedMin = if (type == HabitType.NUMERIC) {
                        minTargetText.replace(',', '.').toDoubleOrNull()?.takeIf { it >= 0.0 }
                    } else null
                    val parsedStep = (stepText.replace(',', '.').toDoubleOrNull() ?: 1.0).coerceAtLeast(0.1)
                    val param = when (scheduleType) {
                        ScheduleType.DAILY -> 127
                        ScheduleType.WEEKDAYS -> weekdayMask.takeIf { it > 0 } ?: 127
                        ScheduleType.TIMES_PER_WEEK -> timesPerWeek.coerceIn(1, 7)
                        ScheduleType.EVERY_N_DAYS -> everyNDays.coerceIn(2, 60)
                    }
                    val rHour = if (reminderEnabled) (reminderHourText.toIntOrNull() ?: 20).coerceIn(0, 23) else null
                    val rMin = if (reminderEnabled) (reminderMinuteText.toIntOrNull() ?: 0).coerceIn(0, 59) else null

                    val base = initialHabit ?: Habit(
                        name = name.trim(),
                        createdEpochDay = today.toEpochDay(),
                        progressionBaselineEpochDay = today.toEpochDay()
                    )
                    val targetChanged = isEdit && base.targetValue != parsedTarget
                    val result = base.copy(
                        name = name.trim().take(100),
                        type = type,
                        goalType = goalType,
                        targetValue = parsedTarget,
                        minTargetValue = parsedMin,
                        minGoalLabel = if (type == HabitType.BOOLEAN) minGoalLabel.trim().take(100) else "",
                        stepValue = parsedStep,
                        unit = unit.trim().take(24),
                        scheduleType = scheduleType,
                        scheduleParam = param,
                        timeOfDay = timeOfDay,
                        category = category.trim().take(32),
                        colorArgb = colorArgb,
                        reminderHour = rHour,
                        reminderMinute = rMin,
                        progressionEnabled = type == HabitType.NUMERIC && progEnabled,
                        progressionStep = (progStepText.replace(',', '.').toDoubleOrNull() ?: 1.0).coerceAtLeast(0.1),
                        progressionThreshold = (progThresholdText.toIntOrNull() ?: 14).coerceIn(2, 180),
                        progressionBaselineEpochDay = if (targetChanged) today.toEpochDay() else base.progressionBaselineEpochDay
                    )
                    onSave(result)
                }
            ) {
                Text(strings.save, fontWeight = FontWeight.Bold)
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .padding(bottom = 44.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Card 1: Name, Type, Goal & Mini-goal
            ExpressiveCard {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(100) },
                    label = { Text(strings.habitName) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(12.dp))
                SectionLabel(strings.habitType)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                ) {
                    FilterChip(
                        selected = type == HabitType.BOOLEAN,
                        onClick = { type = HabitType.BOOLEAN },
                        label = { Text(strings.typeBoolean, maxLines = 1, softWrap = false) }
                    )
                    FilterChip(
                        selected = type == HabitType.NUMERIC,
                        onClick = { type = HabitType.NUMERIC },
                        label = { Text(strings.typeNumeric, maxLines = 1, softWrap = false) }
                    )
                }

                Spacer(Modifier.height(8.dp))
                SectionLabel(strings.goalDirection)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    GoalType.entries.forEach { gt ->
                        FilterChip(
                            selected = goalType == gt,
                            onClick = { goalType = gt },
                            label = { Text(strings.goalLabel(gt), maxLines = 1, softWrap = false) }
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                if (type == HabitType.NUMERIC) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = targetText,
                            onValueChange = { s -> targetText = s.filter { it.isDigit() || it == '.' || it == ',' } },
                            label = { Text(strings.targetLabel, maxLines = 1) },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = minTargetText,
                            onValueChange = { s -> minTargetText = s.filter { it.isDigit() || it == '.' || it == ',' } },
                            label = { Text(strings.minTargetLabel, maxLines = 1) },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = stepText,
                            onValueChange = { s -> stepText = s.filter { it.isDigit() || it == '.' || it == ',' } },
                            label = { Text(strings.stepLabel, maxLines = 1) },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = unit,
                            onValueChange = { unit = it.take(24) },
                            label = { Text(strings.unitLabel, maxLines = 1) },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    OutlinedTextField(
                        value = minGoalLabel,
                        onValueChange = { minGoalLabel = it.take(100) },
                        label = { Text(strings.minGoalHintLabel) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = strings.minGoalExplain,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Card 2: Schedule & Time of day (CIS Mon–Sun, centered non-wrapping day buttons)
            ExpressiveCard {
                SectionLabel(strings.scheduleLabel)
                Spacer(Modifier.height(4.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ScheduleType.entries.forEach { st ->
                        FilterChip(
                            selected = scheduleType == st,
                            onClick = { scheduleType = st },
                            label = { Text(strings.scheduleLabel(st), maxLines = 1, softWrap = false) }
                        )
                    }
                }

                when (scheduleType) {
                    ScheduleType.WEEKDAYS -> {
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            for (d in 1..7) {
                                val bit = ScheduleEvaluator.weekdayBit(d)
                                val active = (weekdayMask and bit) != 0
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            if (active) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.surfaceContainerHigh
                                        )
                                        .clickable {
                                            val next = weekdayMask xor bit
                                            if (next != 0) weekdayMask = next
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = strings.weekdayShorts[d - 1],
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                    ScheduleType.TIMES_PER_WEEK -> {
                        Spacer(Modifier.height(8.dp))
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                        ) {
                            (1..7).forEach { n ->
                                FilterChip(
                                    selected = timesPerWeek == n,
                                    onClick = { timesPerWeek = n },
                                    label = { Text("$n×", maxLines = 1, softWrap = false) }
                                )
                            }
                        }
                    }
                    ScheduleType.EVERY_N_DAYS -> {
                        Spacer(Modifier.height(8.dp))
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                        ) {
                            listOf(2, 3, 4, 5, 7).forEach { n ->
                                FilterChip(
                                    selected = everyNDays == n,
                                    onClick = { everyNDays = n },
                                    label = { Text("$n ${strings.daysShort}", maxLines = 1, softWrap = false) }
                                )
                            }
                        }
                    }
                    ScheduleType.DAILY -> {}
                }

                Spacer(Modifier.height(12.dp))
                SectionLabel(strings.timeOfDayLabel)
                Spacer(Modifier.height(4.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TimeOfDay.entries.forEach { tod ->
                        FilterChip(
                            selected = timeOfDay == tod,
                            onClick = { timeOfDay = tod },
                            label = { Text(strings.timeOfDayLabel(tod), maxLines = 1, softWrap = false) }
                        )
                    }
                }
            }

            // Card 3: Category & Full Custom Color Picker (Presets + HEX / Palette)
            ExpressiveCard(horizontalAlignment = Alignment.CenterHorizontally) {
                SectionLabel(strings.categoryLabel, Modifier.fillMaxWidth())
                Spacer(Modifier.height(4.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    strings.defaultCategories.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = if (category == cat) "" else cat },
                            label = { Text(cat, maxLines = 1, softWrap = false) }
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it.take(32) },
                    label = { Text(strings.categoryLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(14.dp))
                SectionLabel(strings.colorLabel, Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HabitPaletteColors.forEach { c ->
                        val selected = (colorArgb and 0xFFFFFFL) == (c and 0xFFFFFFL)
                        val col = Color(c)
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(col)
                                .border(
                                    width = if (selected) 3.dp else 0.dp,
                                    color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { colorArgb = c },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(
                                    Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = contrastingOnColor(col),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                val chosenColor = Color(colorArgb)
                Surface(
                    shape = CircleShape,
                    color = chosenColor.copy(alpha = 0.2f),
                    modifier = Modifier
                        .clip(CircleShape)
                        .border(2.dp, chosenColor, CircleShape)
                        .clickable { showColorPicker = true }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(chosenColor)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "${strings.customColorBtn} · #${argbToHex6(colorArgb)}",
                            style = MaterialTheme.typography.labelLarge,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Card 4: Smart Progression & Reminder
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                if (type == HabitType.NUMERIC) {
                    ExpressiveCard(position = ExpressiveGroupPos.TOP) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                Text(strings.smartProgression, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = strings.smartProgressionDesc,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(checked = progEnabled, onCheckedChange = { progEnabled = it })
                        }
                        if (progEnabled) {
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedTextField(
                                    value = progStepText,
                                    onValueChange = { s -> progStepText = s.filter { it.isDigit() || it == '.' || it == ',' } },
                                    label = { Text(strings.progressionStep, maxLines = 1) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(16.dp),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = progThresholdText,
                                    onValueChange = { s -> progThresholdText = s.filter { it.isDigit() }.take(3) },
                                    label = { Text(strings.progressionAfter, maxLines = 1) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(16.dp),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                ExpressiveCard(
                    position = if (type == HabitType.NUMERIC) ExpressiveGroupPos.BOTTOM else ExpressiveGroupPos.SINGLE
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(strings.reminderLabel, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = strings.reminderDesc,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = reminderEnabled,
                            onCheckedChange = { enabled ->
                                reminderEnabled = enabled
                                if (enabled) onRequestNotificationPermission()
                            }
                        )
                    }
                    if (reminderEnabled) {
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            OutlinedTextField(
                                value = reminderHourText,
                                onValueChange = { s -> reminderHourText = s.filter { it.isDigit() }.take(2) },
                                label = { Text("HH") },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.width(92.dp)
                            )
                            Text(" : ", style = MaterialTheme.typography.titleLarge)
                            OutlinedTextField(
                                value = reminderMinuteText,
                                onValueChange = { s -> reminderMinuteText = s.filter { it.isDigit() }.take(2) },
                                label = { Text("MM") },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.width(92.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showColorPicker) {
        ColorPickerDialog(
            initialColorArgb = colorArgb,
            title = strings.colorPickerTitle,
            hexLabel = strings.hexCodeLabel,
            confirmText = strings.save,
            cancelText = strings.cancel,
            onDismiss = { showColorPicker = false },
            onConfirm = { chosen ->
                colorArgb = chosen
                showColorPicker = false
            }
        )
    }
}

@Composable
private fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier
    )
}
