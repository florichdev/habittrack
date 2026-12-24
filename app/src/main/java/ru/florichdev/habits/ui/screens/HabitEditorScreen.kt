package ru.florichdev.habits.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import ru.florichdev.habits.ui.components.LiquidPillChip
import ru.florichdev.habits.ui.components.argbToHex6
import ru.florichdev.habits.ui.components.formatNumClean
import ru.florichdev.habits.ui.components.liquidGlassSurface
import ru.florichdev.habits.ui.i18n.LocalStrings
import ru.florichdev.habits.ui.i18n.goalLabel
import ru.florichdev.habits.ui.i18n.scheduleLabel
import ru.florichdev.habits.ui.i18n.timeOfDayLabel
import ru.florichdev.habits.ui.theme.HabitPaletteColors
import ru.florichdev.habits.ui.theme.LocalSemanticColors
import ru.florichdev.habits.ui.theme.LocalUiTokens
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
    val sem = LocalSemanticColors.current
    val tokens = LocalUiTokens.current
    val isEdit = initialHabit != null

    var name by remember { mutableStateOf(initialHabit?.name ?: "") }
    var description by remember { mutableStateOf(initialHabit?.description ?: "") }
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
    var validationError by remember { mutableStateOf<String?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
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
                text = if (isEdit) strings.editHabit else strings.addHabit,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f)
            )
            Button(
                enabled = name.trim().isNotEmpty(),
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                onClick = {
                    val isEn = strings.appTitle == "HabitTrack"
                    validationError = null
                    val parsedTarget = if (type == HabitType.NUMERIC) {
                        val rawT = targetText.replace(',', '.').toDoubleOrNull()
                        if (rawT == null || rawT < 0.0 || !rawT.isFinite()) {
                            validationError = if (isEn) "Target must be a valid number" else "Введите корректную основную цель"
                            return@Button
                        }
                        if (goalType == GoalType.AT_LEAST && rawT <= 0.0) {
                            validationError = if (isEn) "Target must be > 0 for Build habits" else "Для цели «Выполнить» значение должно быть > 0"
                            return@Button
                        }
                        rawT
                    } else 1.0
                    val parsedMin = if (type == HabitType.NUMERIC) {
                        val rawMin = minTargetText.trim()
                        if (rawMin.isEmpty()) null else {
                            val mv = rawMin.replace(',', '.').toDoubleOrNull()
                            if (mv == null || mv < 0.0 || !mv.isFinite()) {
                                validationError = if (isEn) "Mini-goal must be a valid number" else "Введите корректную мини-цель"
                                return@Button
                            }
                            if (goalType == GoalType.AT_LEAST && mv >= parsedTarget) {
                                validationError = if (isEn) "Mini-goal must be smaller than main target" else "Мини-цель должна быть меньше основной цели"
                                return@Button
                            }
                            if (goalType == GoalType.AT_MOST && mv <= parsedTarget) {
                                validationError = if (isEn) "Soft limit must be larger than main limit" else "Мягкий лимит должен быть больше основного"
                                return@Button
                            }
                            mv
                        }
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
                        description = description.trim().take(200),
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
                .padding(bottom = 48.dp),
            verticalArrangement = Arrangement.spacedBy(tokens.itemGap)
        ) {
            // Card 1: Name, Description, Type, Goal & Mini-goal
            ExpressiveCard {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(100) },
                    label = { Text(strings.habitName) },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                val isEnDesc = strings.appTitle == "HabitTrack"
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it.take(200) },
                    label = { Text(if (isEnDesc) "Note / rule (optional)" else "Правило или заметка (опционально)") },
                    maxLines = 2,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(14.dp))
                SectionLabel(strings.habitType)
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LiquidPillChip(
                        text = strings.typeBoolean,
                        selected = type == HabitType.BOOLEAN,
                        onClick = { type = HabitType.BOOLEAN }
                    )
                    LiquidPillChip(
                        text = strings.typeNumeric,
                        selected = type == HabitType.NUMERIC,
                        onClick = { type = HabitType.NUMERIC }
                    )
                }

                Spacer(Modifier.height(14.dp))
                SectionLabel(strings.goalDirection)
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GoalType.entries.forEach { gt ->
                        LiquidPillChip(
                            text = strings.goalLabel(gt),
                            selected = goalType == gt,
                            onClick = { goalType = gt }
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))
                if (type == HabitType.NUMERIC) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = targetText,
                            onValueChange = { s -> targetText = s.filter { it.isDigit() || it == '.' || it == ',' } },
                            label = { Text(strings.targetLabel, maxLines = 1) },
                            singleLine = true,
                            shape = RoundedCornerShape(18.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = minTargetText,
                            onValueChange = { s -> minTargetText = s.filter { it.isDigit() || it == '.' || it == ',' } },
                            label = { Text(strings.minTargetLabel, maxLines = 1) },
                            singleLine = true,
                            shape = RoundedCornerShape(18.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = stepText,
                            onValueChange = { s -> stepText = s.filter { it.isDigit() || it == '.' || it == ',' } },
                            label = { Text(strings.stepLabel, maxLines = 1) },
                            singleLine = true,
                            shape = RoundedCornerShape(18.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = unit,
                            onValueChange = { unit = it.take(24) },
                            label = { Text(strings.unitLabel, maxLines = 1) },
                            singleLine = true,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    OutlinedTextField(
                        value = minGoalLabel,
                        onValueChange = { minGoalLabel = it.take(100) },
                        label = { Text(strings.minGoalHintLabel) },
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = strings.minGoalExplain,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                if (goalType == GoalType.AT_MOST) {
                    Spacer(Modifier.height(6.dp))
                    val isEnHint = strings.appTitle == "HabitTrack"
                    Text(
                        text = if (isEnHint) {
                            "Quit / Limit habits require manual daily check-in so unmarked past days don't break your streak."
                        } else {
                            "Дни отказа или лимита отмечайте вручную, чтобы неотмеченные прошлые дни не обрывали серию."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                validationError?.let { err ->
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = sem.missed,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Card 2: Schedule & Time of day (CIS Mon–Sun)
            ExpressiveCard {
                SectionLabel(strings.scheduleLabel)
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ScheduleType.entries.forEach { st ->
                        LiquidPillChip(
                            text = strings.scheduleLabel(st),
                            selected = scheduleType == st,
                            onClick = { scheduleType = st }
                        )
                    }
                }

                when (scheduleType) {
                    ScheduleType.WEEKDAYS -> {
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            for (d in 1..7) {
                                val bit = ScheduleEvaluator.weekdayBit(d)
                                val active = (weekdayMask and bit) != 0
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            if (active) MaterialTheme.colorScheme.primary
                                            else sem.emptyCell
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
                        Spacer(Modifier.height(10.dp))
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            (1..7).forEach { n ->
                                LiquidPillChip(
                                    text = "$n×",
                                    selected = timesPerWeek == n,
                                    onClick = { timesPerWeek = n },
                                    contentPadding = PaddingValues(horizontal = 13.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                    ScheduleType.EVERY_N_DAYS -> {
                        Spacer(Modifier.height(10.dp))
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(2, 3, 4, 5, 7).forEach { n ->
                                LiquidPillChip(
                                    text = "$n ${strings.daysShort}",
                                    selected = everyNDays == n,
                                    onClick = { everyNDays = n },
                                    contentPadding = PaddingValues(horizontal = 13.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                    ScheduleType.DAILY -> {}
                }

                Spacer(Modifier.height(16.dp))
                SectionLabel(strings.timeOfDayLabel)
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TimeOfDay.entries.forEach { tod ->
                        LiquidPillChip(
                            text = strings.timeOfDayLabel(tod),
                            selected = timeOfDay == tod,
                            onClick = { timeOfDay = tod }
                        )
                    }
                }
            }

            // Card 3: Category & Full Custom Color Picker
            ExpressiveCard(horizontalAlignment = Alignment.CenterHorizontally) {
                SectionLabel(strings.categoryLabel, Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    strings.defaultCategories.forEach { cat ->
                        LiquidPillChip(
                            text = cat,
                            selected = category == cat,
                            onClick = { category = if (category == cat) "" else cat }
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it.take(32) },
                    label = { Text(strings.categoryLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(16.dp))
                SectionLabel(strings.colorLabel, Modifier.fillMaxWidth())
                Spacer(Modifier.height(10.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HabitPaletteColors.forEachIndexed { idx, c ->
                        val selected = (colorArgb and 0xFFFFFFL) == (c and 0xFFFFFFL)
                        val col = Color(c)
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(38.dp)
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
                                    contentDescription = "${strings.colorLabel} #${idx + 1}",
                                    tint = contrastingOnColor(col),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                val chosenColor = Color(colorArgb)
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(chosenColor.copy(alpha = 0.20f))
                        .border(2.dp, chosenColor, CircleShape)
                        .clickable { showColorPicker = true }
                        .padding(horizontal = 18.dp, vertical = 10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(chosenColor)
                        )
                        Spacer(Modifier.width(9.dp))
                        Text(
                            text = "${strings.customColorBtn} · #${argbToHex6(colorArgb)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Card 4: Smart Progression & Reminder
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (type == HabitType.NUMERIC) {
                    ExpressiveCard(position = ExpressiveGroupPos.TOP) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 14.dp)) {
                                Text(
                                    strings.smartProgression,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = strings.smartProgressionDesc,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(checked = progEnabled, onCheckedChange = { progEnabled = it })
                        }
                        if (progEnabled) {
                            Spacer(Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedTextField(
                                    value = progStepText,
                                    onValueChange = { s -> progStepText = s.filter { it.isDigit() || it == '.' || it == ',' } },
                                    label = { Text(strings.progressionStep, maxLines = 1) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(18.dp),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = progThresholdText,
                                    onValueChange = { s -> progThresholdText = s.filter { it.isDigit() }.take(3) },
                                    label = { Text(strings.progressionAfter, maxLines = 1) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(18.dp),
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
                        Column(modifier = Modifier.weight(1f).padding(end = 14.dp)) {
                            Text(
                                strings.reminderLabel,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(2.dp))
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
                        Spacer(Modifier.height(12.dp))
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
                                shape = RoundedCornerShape(18.dp),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.width(92.dp)
                            )
                            Text(" : ", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                            OutlinedTextField(
                                value = reminderMinuteText,
                                onValueChange = { s -> reminderMinuteText = s.filter { it.isDigit() }.take(2) },
                                label = { Text("MM") },
                                singleLine = true,
                                shape = RoundedCornerShape(18.dp),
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
        fontWeight = FontWeight.ExtraBold,
        modifier = modifier
    )
}
