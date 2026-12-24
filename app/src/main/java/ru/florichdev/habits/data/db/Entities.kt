package ru.florichdev.habits.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import ru.florichdev.habits.domain.model.DayStatus
import ru.florichdev.habits.domain.model.GoalType
import ru.florichdev.habits.domain.model.Habit
import ru.florichdev.habits.domain.model.HabitEntry
import ru.florichdev.habits.domain.model.HabitType
import ru.florichdev.habits.domain.model.PausePeriod
import ru.florichdev.habits.domain.model.ScheduleType
import ru.florichdev.habits.domain.model.TimeOfDay

@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val description: String = "",
    val type: String,
    val goalType: String,
    val targetValue: Double,
    val minTargetValue: Double?,
    val minGoalLabel: String,
    val stepValue: Double,
    val unit: String,
    val scheduleType: String,
    val scheduleParam: Int,
    val timeOfDay: String,
    val category: String,
    val colorArgb: Long,
    val sortOrder: Int,
    val archived: Boolean,
    val createdEpochDay: Long,
    val reminderHour: Int?,
    val reminderMinute: Int?,
    val progressionEnabled: Boolean,
    val progressionStep: Double,
    val progressionThreshold: Int,
    val progressionBaselineEpochDay: Long
)

@Entity(
    tableName = "habit_entries",
    foreignKeys = [
        ForeignKey(
            entity = HabitEntity::class,
            parentColumns = ["id"],
            childColumns = ["habitId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["habitId", "epochDay"], unique = true),
        Index(value = ["epochDay"])
    ]
)
data class HabitEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val habitId: Long,
    val epochDay: Long,
    val status: String,
    val value: Double,
    val targetSnapshot: Double,
    val minTargetSnapshot: Double?,
    val skipReason: String?,
    val note: String
)

@Entity(
    tableName = "pauses",
    foreignKeys = [
        ForeignKey(
            entity = HabitEntity::class,
            parentColumns = ["id"],
            childColumns = ["habitId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["habitId"])]
)
data class PauseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val habitId: Long?,
    val startEpochDay: Long,
    val endEpochDay: Long,
    val reason: String
)

@Entity(
    tableName = "skip_reasons",
    indices = [Index(value = ["label"], unique = true)]
)
data class SkipReasonEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val label: String
)

fun HabitEntity.toDomain(): Habit = Habit(
    id = id,
    name = name,
    description = description,
    type = runCatching { HabitType.valueOf(type) }.getOrDefault(HabitType.BOOLEAN),
    goalType = runCatching { GoalType.valueOf(goalType) }.getOrDefault(GoalType.AT_LEAST),
    targetValue = targetValue,
    minTargetValue = minTargetValue,
    minGoalLabel = minGoalLabel,
    stepValue = stepValue,
    unit = unit,
    scheduleType = runCatching { ScheduleType.valueOf(scheduleType) }.getOrDefault(ScheduleType.DAILY),
    scheduleParam = scheduleParam,
    timeOfDay = runCatching { TimeOfDay.valueOf(timeOfDay) }.getOrDefault(TimeOfDay.ANYTIME),
    category = category,
    colorArgb = colorArgb,
    sortOrder = sortOrder,
    archived = archived,
    createdEpochDay = createdEpochDay,
    reminderHour = reminderHour,
    reminderMinute = reminderMinute,
    progressionEnabled = progressionEnabled,
    progressionStep = progressionStep,
    progressionThreshold = progressionThreshold,
    progressionBaselineEpochDay = progressionBaselineEpochDay
)

fun Habit.toEntity(): HabitEntity = HabitEntity(
    id = id,
    name = name,
    description = description,
    type = type.name,
    goalType = goalType.name,
    targetValue = targetValue,
    minTargetValue = minTargetValue,
    minGoalLabel = minGoalLabel,
    stepValue = stepValue,
    unit = unit,
    scheduleType = scheduleType.name,
    scheduleParam = scheduleParam,
    timeOfDay = timeOfDay.name,
    category = category,
    colorArgb = colorArgb,
    sortOrder = sortOrder,
    archived = archived,
    createdEpochDay = createdEpochDay,
    reminderHour = reminderHour,
    reminderMinute = reminderMinute,
    progressionEnabled = progressionEnabled,
    progressionStep = progressionStep,
    progressionThreshold = progressionThreshold,
    progressionBaselineEpochDay = progressionBaselineEpochDay
)

fun HabitEntryEntity.toDomain(): HabitEntry = HabitEntry(
    id = id,
    habitId = habitId,
    epochDay = epochDay,
    status = runCatching { DayStatus.valueOf(status) }.getOrDefault(DayStatus.NONE),
    value = value,
    targetSnapshot = targetSnapshot,
    minTargetSnapshot = minTargetSnapshot,
    skipReason = skipReason,
    note = note
)

fun HabitEntry.toEntity(): HabitEntryEntity = HabitEntryEntity(
    id = id,
    habitId = habitId,
    epochDay = epochDay,
    status = status.name,
    value = value,
    targetSnapshot = targetSnapshot,
    minTargetSnapshot = minTargetSnapshot,
    skipReason = skipReason,
    note = note
)

fun PauseEntity.toDomain(): PausePeriod = PausePeriod(
    id = id,
    habitId = habitId,
    startEpochDay = startEpochDay,
    endEpochDay = endEpochDay,
    reason = reason
)

fun PausePeriod.toEntity(): PauseEntity = PauseEntity(
    id = id,
    habitId = habitId,
    startEpochDay = startEpochDay,
    endEpochDay = endEpochDay,
    reason = reason
)

