package ru.florichdev.habits.domain.logic

import org.json.JSONArray
import org.json.JSONObject
import ru.florichdev.habits.domain.model.BackupPayload
import ru.florichdev.habits.domain.model.DayStatus
import ru.florichdev.habits.domain.model.GoalType
import ru.florichdev.habits.domain.model.Habit
import ru.florichdev.habits.domain.model.HabitEntry
import ru.florichdev.habits.domain.model.HabitType
import ru.florichdev.habits.domain.model.PausePeriod
import ru.florichdev.habits.domain.model.ScheduleType
import ru.florichdev.habits.domain.model.TimeOfDay
import java.time.LocalDate

object BackupSerializer {

    const val SCHEMA_VERSION = 1
    const val MAX_IMPORT_BYTES = 5 * 1024 * 1024 // 5 MB safety cap
    const val MIN_EPOCH_DAY = 10957L // 2000-01-01
    const val MAX_EPOCH_DAY = 54787L // 2120-01-01

    fun toJson(payload: BackupPayload): String {
        val root = JSONObject()
        root.put("schemaVersion", SCHEMA_VERSION)
        root.put("exportedAtEpochDay", LocalDate.now().toEpochDay())

        val habitsArr = JSONArray()
        for (h in payload.habits) {
            habitsArr.put(JSONObject().apply {
                put("id", h.id)
                put("name", h.name)
                if (h.description.isNotBlank()) put("description", h.description)
                put("type", h.type.name)
                put("goalType", h.goalType.name)
                put("targetValue", h.targetValue)
                if (h.minTargetValue != null) put("minTargetValue", h.minTargetValue)
                put("minGoalLabel", h.minGoalLabel)
                put("stepValue", h.stepValue)
                put("unit", h.unit)
                put("scheduleType", h.scheduleType.name)
                put("scheduleParam", h.scheduleParam)
                put("timeOfDay", h.timeOfDay.name)
                put("category", h.category)
                put("colorArgb", h.colorArgb)
                put("sortOrder", h.sortOrder)
                put("archived", h.archived)
                put("createdEpochDay", h.createdEpochDay)
                if (h.reminderHour != null) put("reminderHour", h.reminderHour)
                if (h.reminderMinute != null) put("reminderMinute", h.reminderMinute)
                put("progressionEnabled", h.progressionEnabled)
                put("progressionStep", h.progressionStep)
                put("progressionThreshold", h.progressionThreshold)
                put("progressionBaselineEpochDay", h.progressionBaselineEpochDay)
            })
        }
        root.put("habits", habitsArr)

        val entriesArr = JSONArray()
        for (e in payload.entries) {
            entriesArr.put(JSONObject().apply {
                put("habitId", e.habitId)
                put("epochDay", e.epochDay)
                put("status", e.status.name)
                put("value", e.value)
                put("targetSnapshot", e.targetSnapshot)
                if (e.minTargetSnapshot != null) put("minTargetSnapshot", e.minTargetSnapshot)
                if (!e.skipReason.isNullOrBlank()) put("skipReason", e.skipReason)
                put("note", e.note)
            })
        }
        root.put("entries", entriesArr)

        val pausesArr = JSONArray()
        for (p in payload.pauses) {
            pausesArr.put(JSONObject().apply {
                if (p.habitId != null) put("habitId", p.habitId)
                put("startEpochDay", p.startEpochDay)
                put("endEpochDay", p.endEpochDay)
                put("reason", p.reason)
            })
        }
        root.put("pauses", pausesArr)

        val reasonsArr = JSONArray()
        payload.skipReasons.forEach { reasonsArr.put(it) }
        root.put("skipReasons", reasonsArr)

        return root.toString(2)
    }

    fun fromJson(raw: String): Result<BackupPayload> = runCatching {
        require(raw.toByteArray(Charsets.UTF_8).size <= MAX_IMPORT_BYTES) {
            "Backup file exceeds 5 MB limit"
        }
        val root = JSONObject(raw)
        val version = root.optInt("schemaVersion", -1)
        require(version in 1..SCHEMA_VERSION) { "Unsupported backup schemaVersion=$version" }

        val habits = mutableListOf<Habit>()
        val hArr = root.optJSONArray("habits") ?: JSONArray()
        for (i in 0 until hArr.length()) {
            val o = hArr.getJSONObject(i)
            val name = o.optString("name", "").trim().take(120)
            if (name.isEmpty()) continue
            habits.add(
                Habit(
                    id = o.optLong("id", 0L),
                    name = name,
                    description = o.optString("description", "").trim().take(200),
                    type = enumOrDefault(o.optString("type"), HabitType.BOOLEAN),
                    goalType = enumOrDefault(o.optString("goalType"), GoalType.AT_LEAST),
                    targetValue = o.optDouble("targetValue", 1.0).takeIf { it.isFinite() && it >= 0.0 } ?: 1.0,
                    minTargetValue = if (o.has("minTargetValue") && !o.isNull("minTargetValue")) {
                        o.optDouble("minTargetValue").takeIf { it.isFinite() && it >= 0.0 }
                    } else null,
                    minGoalLabel = o.optString("minGoalLabel", "").trim().take(120),
                    stepValue = o.optDouble("stepValue", 1.0).takeIf { it.isFinite() && it > 0.0 } ?: 1.0,
                    unit = o.optString("unit", "").trim().take(32),
                    scheduleType = enumOrDefault(o.optString("scheduleType"), ScheduleType.DAILY),
                    scheduleParam = o.optInt("scheduleParam", 127).coerceIn(1, 365),
                    timeOfDay = enumOrDefault(o.optString("timeOfDay"), TimeOfDay.ANYTIME),
                    category = o.optString("category", "").trim().take(40),
                    colorArgb = o.optLong("colorArgb", 0xFF2DD4BFL),
                    sortOrder = o.optInt("sortOrder", i),
                    archived = o.optBoolean("archived", false),
                    createdEpochDay = o.optLong("createdEpochDay", LocalDate.now().toEpochDay())
                        .coerceIn(MIN_EPOCH_DAY, MAX_EPOCH_DAY),
                    reminderHour = if (o.has("reminderHour") && !o.isNull("reminderHour")) {
                        o.optInt("reminderHour").coerceIn(0, 23)
                    } else null,
                    reminderMinute = if (o.has("reminderMinute") && !o.isNull("reminderMinute")) {
                        o.optInt("reminderMinute").coerceIn(0, 59)
                    } else null,
                    progressionEnabled = o.optBoolean("progressionEnabled", false),
                    progressionStep = o.optDouble("progressionStep", 1.0).takeIf { it.isFinite() && it > 0.0 } ?: 1.0,
                    progressionThreshold = o.optInt("progressionThreshold", 14).coerceIn(1, 365),
                    progressionBaselineEpochDay = o.optLong("progressionBaselineEpochDay", LocalDate.now().toEpochDay())
                        .coerceIn(MIN_EPOCH_DAY, MAX_EPOCH_DAY)
                )
            )
        }

        val entries = mutableListOf<HabitEntry>()
        val eArr = root.optJSONArray("entries") ?: JSONArray()
        for (i in 0 until eArr.length()) {
            val o = eArr.getJSONObject(i)
            val ep = o.optLong("epochDay", Long.MIN_VALUE)
            if (ep !in MIN_EPOCH_DAY..MAX_EPOCH_DAY) continue
            entries.add(
                HabitEntry(
                    habitId = o.optLong("habitId", -1L),
                    epochDay = ep,
                    status = enumOrDefault(o.optString("status"), DayStatus.NONE),
                    value = o.optDouble("value", 0.0).takeIf { it.isFinite() && it >= 0.0 } ?: 0.0,
                    targetSnapshot = o.optDouble("targetSnapshot", 1.0).takeIf { it.isFinite() && it >= 0.0 } ?: 1.0,
                    minTargetSnapshot = if (o.has("minTargetSnapshot") && !o.isNull("minTargetSnapshot")) {
                        o.optDouble("minTargetSnapshot").takeIf { it.isFinite() && it >= 0.0 }
                    } else null,
                    skipReason = o.optString("skipReason", "").trim().take(60).ifEmpty { null },
                    note = o.optString("note", "").trim().take(400)
                )
            )
        }

        val pauses = mutableListOf<PausePeriod>()
        val pArr = root.optJSONArray("pauses") ?: JSONArray()
        for (i in 0 until pArr.length()) {
            val o = pArr.getJSONObject(i)
            val s = o.optLong("startEpochDay", Long.MIN_VALUE)
            val e = o.optLong("endEpochDay", s)
            if (s in MIN_EPOCH_DAY..MAX_EPOCH_DAY && e in MIN_EPOCH_DAY..MAX_EPOCH_DAY && s <= e) {
                pauses.add(
                    PausePeriod(
                        habitId = if (o.has("habitId") && !o.isNull("habitId")) o.optLong("habitId") else null,
                        startEpochDay = s,
                        endEpochDay = e,
                        reason = o.optString("reason", "").trim().take(80)
                    )
                )
            }
        }

        val reasons = mutableListOf<String>()
        val rArr = root.optJSONArray("skipReasons") ?: JSONArray()
        for (i in 0 until rArr.length()) {
            val s = rArr.optString(i, "").trim().take(60)
            if (s.isNotEmpty()) reasons.add(s)
        }

        BackupPayload(
            schemaVersion = version,
            habits = habits,
            entries = entries,
            pauses = pauses,
            skipReasons = reasons.distinct()
        )
    }

    /**
     * Exports full habit history to Excel-friendly UTF-8 BOM CSV with `;` delimiter
     * and strict CSV Formula Injection protection (`=`, `+`, `-`, `@`, `\t`, `\r`).
     */
    fun toCsv(habits: List<Habit>, entries: List<HabitEntry>): String {
        val habitMap = habits.associateBy { it.id }
        val sb = StringBuilder()
        sb.append('\uFEFF')
        sb.appendLine("Date;Habit;Category;Status;Value;Target;MinTarget;Unit;SkipReason;Note")

        val sorted = entries.sortedWith(compareByDescending<HabitEntry> { it.epochDay }.thenBy { it.habitId })
        for (e in sorted) {
            val h = habitMap[e.habitId] ?: continue
            val dateStr = LocalDate.ofEpochDay(e.epochDay).toString()
            val row = listOf(
                dateStr,
                h.name,
                h.category,
                e.status.name,
                formatNum(e.value),
                formatNum(e.targetSnapshot),
                e.minTargetSnapshot?.let { formatNum(it) } ?: "",
                h.unit,
                e.skipReason ?: "",
                e.note
            ).joinToString(";") { csvEscape(it) }
            sb.appendLine(row)
        }
        return sb.toString()
    }

    fun csvEscape(raw: String): String {
        var s = raw.replace("\r\n", " ").replace('\n', ' ').replace('\r', ' ')
        if (s.isNotEmpty() && s[0] in charArrayOf('=', '+', '-', '@', '\t', '\r')) {
            s = "'$s"
        }
        val needsQuotes = s.contains(';') || s.contains('"') || s.contains(',')
        return if (needsQuotes) {
            "\"${s.replace("\"", "\"\"")}\""
        } else {
            s
        }
    }

    private fun formatNum(v: Double): String {
        return if (v % 1.0 == 0.0) v.toLong().toString() else String.format(java.util.Locale.US, "%.2f", v)
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(name: String?, default: T): T {
        if (name.isNullOrBlank()) return default
        return runCatching { enumValueOf<T>(name) }.getOrDefault(default)
    }
}

