package ru.florichdev.habits.data.repository

import android.content.Context
import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import ru.florichdev.habits.data.db.HabitsDatabase
import ru.florichdev.habits.data.db.SkipReasonEntity
import ru.florichdev.habits.data.db.toDomain
import ru.florichdev.habits.data.db.toEntity
import ru.florichdev.habits.domain.logic.BackupSerializer
import ru.florichdev.habits.domain.logic.ScheduleEvaluator
import ru.florichdev.habits.domain.model.BackupPayload
import ru.florichdev.habits.domain.model.DayStatus
import ru.florichdev.habits.domain.model.GoalType
import ru.florichdev.habits.domain.model.Habit
import ru.florichdev.habits.domain.model.HabitEntry
import ru.florichdev.habits.domain.model.HabitType
import ru.florichdev.habits.domain.model.PausePeriod
import ru.florichdev.habits.notifications.ReminderScheduler
import ru.florichdev.habits.widget.HabitWidgetReceiver

class HabitRepository(
    private val context: Context,
    private val db: HabitsDatabase
) {
    val habitsFlow: Flow<List<Habit>> =
        db.habitDao().observeAll().map { list -> list.map { it.toDomain() } }

    val entriesFlow: Flow<List<HabitEntry>> =
        db.entryDao().observeAll().map { list -> list.map { it.toDomain() } }

    val pausesFlow: Flow<List<PausePeriod>> =
        db.pauseDao().observeAll().map { list -> list.map { it.toDomain() } }

    val skipReasonsFlow: Flow<List<String>> =
        db.skipReasonDao().observeAll().map { list -> list.map { it.label } }

    suspend fun getActiveHabits(): List<Habit> = db.habitDao().getActive().map { it.toDomain() }

    suspend fun getHabitById(id: Long): Habit? = db.habitDao().getById(id)?.toDomain()

    suspend fun getEntriesForDay(epochDay: Long): List<HabitEntry> =
        db.entryDao().getEntriesForDay(epochDay).map { it.toDomain() }

    suspend fun getEntriesForHabitInRange(habitId: Long, startEpochDay: Long, endEpochDay: Long): List<HabitEntry> =
        db.entryDao().getEntriesForHabitInRange(habitId, startEpochDay, endEpochDay).map { it.toDomain() }

    suspend fun getAllPauses(): List<PausePeriod> = db.pauseDao().getAll().map { it.toDomain() }

    suspend fun saveHabit(habit: Habit): Long {
        val isNew = habit.id == 0L
        val finalHabit = if (isNew) {
            val nextOrder = (db.habitDao().getAll().maxOfOrNull { it.sortOrder } ?: -1) + 1
            habit.copy(sortOrder = nextOrder)
        } else {
            habit
        }
        val id = if (isNew) {
            db.habitDao().insert(finalHabit.toEntity())
        } else {
            db.habitDao().update(finalHabit.toEntity())
            finalHabit.id
        }
        val saved = finalHabit.copy(id = id)
        if (saved.archived || saved.reminderHour == null || saved.reminderMinute == null) {
            ReminderScheduler.cancel(context, saved.id)
        } else {
            ReminderScheduler.schedule(context, saved)
        }
        HabitWidgetReceiver.requestUpdate(context)
        return id
    }

    suspend fun setArchived(habitId: Long, archived: Boolean) {
        db.habitDao().setArchived(habitId, archived)
        if (archived) {
            ReminderScheduler.cancel(context, habitId)
        } else {
            db.habitDao().getById(habitId)?.toDomain()?.let { h ->
                if (h.reminderHour != null && h.reminderMinute != null) {
                    ReminderScheduler.schedule(context, h)
                }
            }
        }
        HabitWidgetReceiver.requestUpdate(context)
    }

    suspend fun deleteHabit(habitId: Long) {
        ReminderScheduler.cancel(context, habitId)
        db.habitDao().deleteById(habitId)
        HabitWidgetReceiver.requestUpdate(context)
    }

    suspend fun swapSortOrder(first: Habit, second: Habit) {
        db.withTransaction {
            db.habitDao().updateSortOrder(first.id, second.sortOrder)
            db.habitDao().updateSortOrder(second.id, first.sortOrder)
        }
        HabitWidgetReceiver.requestUpdate(context)
    }

    /**
     * 1-tap toggle for BOOLEAN habits (DONE <-> NONE) or +step increment for NUMERIC habits.
     */
    suspend fun quickTapDay(habitId: Long, epochDay: Long) {
        db.withTransaction {
            val habit = db.habitDao().getById(habitId)?.toDomain() ?: return@withTransaction
            val existing = db.entryDao().getEntry(habitId, epochDay)?.toDomain()

            if (habit.type == HabitType.BOOLEAN) {
                val nextStatus = if (existing?.status == DayStatus.DONE) DayStatus.NONE else DayStatus.DONE
                val nextVal = if (nextStatus == DayStatus.DONE) habit.targetValue else 0.0
                upsertEntry(
                    habit = habit,
                    epochDay = epochDay,
                    status = nextStatus,
                    value = nextVal,
                    skipReason = if (nextStatus == DayStatus.DONE) null else existing?.skipReason,
                    note = existing?.note ?: ""
                )
            } else {
                val baseVal = existing?.value ?: 0.0
                val nextVal = (baseVal + habit.stepValue).coerceAtLeast(0.0)
                val effTarget = existing?.targetSnapshot ?: habit.targetValue
                val effMinTarget = existing?.minTargetSnapshot ?: habit.minTargetValue
                val status = ScheduleEvaluator.evaluateNumericStatus(
                    habit.goalType,
                    nextVal,
                    effTarget,
                    effMinTarget
                )
                upsertEntry(
                    habit = habit,
                    epochDay = epochDay,
                    status = status,
                    value = nextVal,
                    skipReason = if (status == DayStatus.DONE || status == DayStatus.MIN_DONE) null else existing?.skipReason,
                    note = existing?.note ?: ""
                )
            }
        }
        HabitWidgetReceiver.requestUpdate(context)
    }

    /**
     * Direct status update (used by BottomSheet AND Notification Shade Action buttons!).
     */
    suspend fun setDayStatus(
        habitId: Long,
        epochDay: Long,
        status: DayStatus,
        customValue: Double? = null,
        skipReason: String? = null,
        note: String? = null
    ) {
        db.withTransaction {
            val habit = db.habitDao().getById(habitId)?.toDomain() ?: return@withTransaction
            val existing = db.entryDao().getEntry(habitId, epochDay)?.toDomain()
            val effTarget = existing?.targetSnapshot ?: habit.targetValue
            val effMinTarget = existing?.minTargetSnapshot ?: habit.minTargetValue

            val resolvedValue = when {
                customValue != null -> customValue.coerceAtLeast(0.0)
                status == DayStatus.DONE -> effTarget
                status == DayStatus.MIN_DONE -> effMinTarget ?: if (habit.type == HabitType.BOOLEAN) 0.5 else effTarget
                status == DayStatus.NONE -> 0.0
                else -> existing?.value ?: 0.0
            }

            val resolvedStatus = if (
                customValue != null &&
                habit.type == HabitType.NUMERIC &&
                status != DayStatus.FROZEN &&
                status != DayStatus.NONE &&
                status != DayStatus.MISSED
            ) {
                ScheduleEvaluator.evaluateNumericStatus(
                    habit.goalType,
                    resolvedValue,
                    effTarget,
                    effMinTarget
                )
            } else {
                status
            }

            upsertEntry(
                habit = habit,
                epochDay = epochDay,
                status = resolvedStatus,
                value = resolvedValue,
                skipReason = skipReason ?: if (resolvedStatus == DayStatus.MISSED) existing?.skipReason else null,
                note = note ?: existing?.note ?: ""
            )
        }
        HabitWidgetReceiver.requestUpdate(context)
    }

    private suspend fun upsertEntry(
        habit: Habit,
        epochDay: Long,
        status: DayStatus,
        value: Double,
        skipReason: String?,
        note: String
    ) {
        if (epochDay < habit.createdEpochDay && status != DayStatus.NONE) {
            db.habitDao().updateCreatedEpochDay(habit.id, epochDay)
        }
        val existing = db.entryDao().getEntry(habit.id, epochDay)
        if (status == DayStatus.NONE && value == 0.0 && skipReason.isNullOrBlank() && note.isBlank()) {
            if (existing != null) db.entryDao().deleteEntry(habit.id, epochDay)
        } else {
            val entity = HabitEntry(
                id = existing?.id ?: 0L,
                habitId = habit.id,
                epochDay = epochDay,
                status = status,
                value = value,
                targetSnapshot = existing?.targetSnapshot ?: habit.targetValue,
                minTargetSnapshot = existing?.minTargetSnapshot ?: habit.minTargetValue,
                skipReason = skipReason?.trim()?.ifEmpty { null },
                note = note.trim()
            ).toEntity()
            db.entryDao().upsert(entity)
        }
    }

    suspend fun acceptProgression(habitId: Long, newTarget: Double, todayEpochDay: Long) {
        val habit = db.habitDao().getById(habitId)?.toDomain() ?: return
        val updated = habit.copy(
            targetValue = newTarget,
            progressionBaselineEpochDay = todayEpochDay + 1L
        )
        db.habitDao().update(updated.toEntity())
        HabitWidgetReceiver.requestUpdate(context)
    }

    suspend fun dismissProgression(habitId: Long, todayEpochDay: Long) {
        val habit = db.habitDao().getById(habitId)?.toDomain() ?: return
        val updated = habit.copy(progressionBaselineEpochDay = todayEpochDay + 1L)
        db.habitDao().update(updated.toEntity())
    }

    suspend fun addPause(habitId: Long?, startEpochDay: Long, endEpochDay: Long, reason: String) {
        val s = minOf(startEpochDay, endEpochDay)
        val e = maxOf(startEpochDay, endEpochDay)
        db.pauseDao().insert(PausePeriod(habitId = habitId, startEpochDay = s, endEpochDay = e, reason = reason.trim()).toEntity())
        HabitWidgetReceiver.requestUpdate(context)
    }

    suspend fun deletePause(pauseId: Long) {
        db.pauseDao().deleteById(pauseId)
        HabitWidgetReceiver.requestUpdate(context)
    }

    suspend fun addSkipReason(label: String) {
        val clean = label.trim().take(60)
        if (clean.isNotEmpty()) {
            db.skipReasonDao().insert(SkipReasonEntity(label = clean))
        }
    }

    suspend fun exportJson(): String {
        val payload = BackupPayload(
            habits = db.habitDao().getAll().map { it.toDomain() },
            entries = db.entryDao().getAll().map { it.toDomain() },
            pauses = db.pauseDao().getAll().map { it.toDomain() },
            skipReasons = db.skipReasonDao().getAll().map { it.label }
        )
        return BackupSerializer.toJson(payload)
    }

    suspend fun exportCsv(): String {
        val habits = db.habitDao().getAll().map { it.toDomain() }
        val entries = db.entryDao().getAll().map { it.toDomain() }
        return BackupSerializer.toCsv(habits, entries)
    }

    suspend fun importJson(raw: String): Result<Int> = withContext(Dispatchers.IO) {
        val parsed = BackupSerializer.fromJson(raw).getOrElse { return@withContext Result.failure(it) }
        runCatching {
            val oldIds = db.habitDao().getAll().map { it.id }

            db.withTransaction {
                db.pauseDao().deleteAll()
                db.entryDao().deleteAll()
                db.habitDao().deleteAll()
                db.skipReasonDao().deleteAll()

                val idMap = mutableMapOf<Long, Long>()
                for (h in parsed.habits) {
                    val newId = db.habitDao().insert(h.copy(id = 0L).toEntity())
                    if (h.id >= 0L && !idMap.containsKey(h.id)) idMap[h.id] = newId
                }
                for (e in parsed.entries) {
                    val mappedId = idMap[e.habitId] ?: continue
                    db.entryDao().upsert(e.copy(id = 0L, habitId = mappedId).toEntity())
                }
                for (p in parsed.pauses) {
                    val mappedId = p.habitId?.let { idMap[it] }
                    if (p.habitId == null || mappedId != null) {
                        db.pauseDao().insert(p.copy(id = 0L, habitId = mappedId).toEntity())
                    }
                }
                val isRuSys = java.util.Locale.getDefault().language in setOf("ru", "uk", "be", "kk")
                val reasons = parsed.skipReasons.ifEmpty {
                    if (isRuSys) listOf("Устал", "Болел", "Забыл", "Не было времени")
                    else listOf("Tired", "Sick", "Forgot", "No time")
                }
                reasons.forEach { db.skipReasonDao().insert(SkipReasonEntity(label = it)) }
            }

            // Cancel old alarms strictly after DB transaction succeeds
            oldIds.forEach { ReminderScheduler.cancel(context, it) }
            rescheduleAllReminders()
            HabitWidgetReceiver.requestUpdate(context)
            parsed.habits.size
        }
    }

    /**
     * Non-destructive JSON merge: matches existing habits by normalized (name, type),
     * adds new habits, merges entries keeping richer status/notes, and unions pauses & skip reasons.
     */
    suspend fun mergeJson(raw: String): Result<Int> = withContext(Dispatchers.IO) {
        val parsed = BackupSerializer.fromJson(raw).getOrElse { return@withContext Result.failure(it) }
        runCatching {
            db.withTransaction {
                val existingHabits = db.habitDao().getAll().map { it.toDomain() }
                val existingByKey = existingHabits.associateBy {
                    it.name.trim().lowercase() to it.type
                }.toMutableMap()
                var nextSortOrder = (existingHabits.maxOfOrNull { it.sortOrder } ?: -1) + 1

                val idMap = mutableMapOf<Long, Long>()
                for (incoming in parsed.habits) {
                    val key = incoming.name.trim().lowercase() to incoming.type
                    val match = existingByKey[key]
                    if (match != null) {
                        if (incoming.id >= 0L && !idMap.containsKey(incoming.id)) {
                            idMap[incoming.id] = match.id
                        }
                        if (match.description.isBlank() && incoming.description.isNotBlank()) {
                            db.habitDao().update(match.copy(description = incoming.description).toEntity())
                        }
                        if (incoming.createdEpochDay < match.createdEpochDay) {
                            db.habitDao().updateCreatedEpochDay(match.id, incoming.createdEpochDay)
                        }
                    } else {
                        val newId = db.habitDao().insert(
                            incoming.copy(id = 0L, sortOrder = nextSortOrder++).toEntity()
                        )
                        if (incoming.id >= 0L && !idMap.containsKey(incoming.id)) {
                            idMap[incoming.id] = newId
                        }
                        existingByKey[key] = incoming.copy(id = newId)
                    }
                }

                val existingEntries = db.entryDao().getAll()
                    .associateBy { it.habitId to it.epochDay }
                for (e in parsed.entries) {
                    val mappedId = idMap[e.habitId] ?: continue
                    val local = existingEntries[mappedId to e.epochDay]?.toDomain()
                    if (local == null) {
                        db.entryDao().upsert(e.copy(id = 0L, habitId = mappedId).toEntity())
                    } else {
                        val localRank = statusMergeRank(local.status)
                        val incRank = statusMergeRank(e.status)
                        val preferIncoming = incRank > localRank ||
                            (incRank == localRank && e.value > local.value)
                        val winner = if (preferIncoming) e else local
                        val mergedNote = local.note.ifBlank { e.note }
                        val mergedReason = local.skipReason ?: e.skipReason
                        if (winner !== local || mergedNote != local.note || mergedReason != local.skipReason) {
                            db.entryDao().upsert(
                                local.copy(
                                    status = winner.status,
                                    value = winner.value,
                                    targetSnapshot = winner.targetSnapshot,
                                    minTargetSnapshot = winner.minTargetSnapshot ?: local.minTargetSnapshot,
                                    skipReason = mergedReason,
                                    note = mergedNote
                                ).toEntity()
                            )
                        }
                    }
                }

                val existingPauses = db.pauseDao().getAll()
                    .map { Triple(it.habitId, it.startEpochDay, it.endEpochDay) }
                    .toHashSet()
                for (p in parsed.pauses) {
                    val mappedId = p.habitId?.let { idMap[it] }
                    if (p.habitId == null || mappedId != null) {
                        val key = Triple(mappedId, p.startEpochDay, p.endEpochDay)
                        if (existingPauses.add(key)) {
                            db.pauseDao().insert(p.copy(id = 0L, habitId = mappedId).toEntity())
                        }
                    }
                }

                parsed.skipReasons.forEach { r ->
                    db.skipReasonDao().insert(SkipReasonEntity(label = r))
                }
            }

            rescheduleAllReminders()
            HabitWidgetReceiver.requestUpdate(context)
            parsed.habits.size
        }
    }

    private fun statusMergeRank(status: DayStatus): Int = when (status) {
        DayStatus.DONE -> 4
        DayStatus.MIN_DONE -> 3
        DayStatus.FROZEN -> 2
        DayStatus.MISSED -> 1
        DayStatus.NONE -> 0
    }

    suspend fun rescheduleAllReminders() {
        val active = getActiveHabits()
        active.forEach { h ->
            if (h.reminderHour != null && h.reminderMinute != null) {
                ReminderScheduler.schedule(context, h)
            }
        }
    }
}

