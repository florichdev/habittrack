package ru.florichdev.habits.notifications

import android.Manifest
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import ru.florichdev.habits.HabitsApp
import ru.florichdev.habits.MainActivity
import ru.florichdev.habits.R
import ru.florichdev.habits.domain.logic.LogicalClock
import ru.florichdev.habits.domain.logic.ScheduleEvaluator
import ru.florichdev.habits.domain.model.AppLanguage
import ru.florichdev.habits.domain.model.DayStatus
import ru.florichdev.habits.domain.model.ScheduleType
import java.util.Locale

class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val habitId = intent.getLongExtra(ReminderScheduler.EXTRA_HABIT_ID, -1L)
        if (habitId <= 0L) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as? HabitsApp ?: return@launch
                val repo = app.container.repository
                val settings = app.container.settingsStore.getCurrent()
                val habit = repo.getHabitById(habitId) ?: return@launch

                val isSnooze = intent.getBooleanExtra(ReminderScheduler.EXTRA_ONE_SHOT_SNOOZE, false)
                // Reschedule daily alarm strictly when triggered by regular schedule (not a 30m snooze)
                if (!habit.archived && habit.reminderHour != null && habit.reminderMinute != null) {
                    if (!isSnooze) ReminderScheduler.schedule(context, habit, forceNextDay = false)
                } else {
                    return@launch
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED
                ) {
                    return@launch
                }

                val today = LogicalClock.logicalToday(settings.dayCutoffHour)
                val todayEpoch = today.toEpochDay()
                val pauses = repo.getAllPauses()
                val todayEntry = repo.getEntriesForDay(todayEpoch).firstOrNull { it.habitId == habitId }
                val currentStatus = ScheduleEvaluator.resolveDayStatus(habit, todayEpoch, todayEntry, pauses)

                if (currentStatus == DayStatus.DONE ||
                    currentStatus == DayStatus.MIN_DONE ||
                    currentStatus == DayStatus.FROZEN ||
                    !ScheduleEvaluator.isScheduledOn(habit, today)
                ) {
                    return@launch
                }

                // Skip notification for TIMES_PER_WEEK habits once weekly quota is already satisfied
                if (habit.scheduleType == ScheduleType.TIMES_PER_WEEK) {
                    val ws = LogicalClock.startOfIsoWeek(today).toEpochDay()
                    val we = ws + 6L
                    val weekEntries = repo.getEntriesForHabitInRange(habitId, ws, we).associateBy { it.epochDay }
                    val doneThisWeek = (ws..we).count { d ->
                        val st = ScheduleEvaluator.resolveDayStatus(habit, d, weekEntries[d], pauses)
                        st == DayStatus.DONE || st == DayStatus.MIN_DONE
                    }
                    if (doneThisWeek >= habit.scheduleParam.coerceIn(1, 7)) {
                        return@launch
                    }
                }

                val isRuSys = Locale.getDefault().language in setOf("ru", "uk", "be", "kk")
                val isEn = settings.language == AppLanguage.EN ||
                    (settings.language == AppLanguage.SYSTEM && !isRuSys)
                val defaultPrompt = if (isEn) "Time to check in" else "Пора отметить привычку"
                val doneLabel = if (isEn) "Done" else "Выполнено"
                val minLabel = if (isEn) "Minimum" else "Минимум"

                val openIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
                val openPi = PendingIntent.getActivity(
                    context,
                    habitId.toInt(),
                    openIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                val donePi = actionPendingIntent(context, habitId, todayEpoch, DayStatus.DONE, 100_000)
                val minPi = actionPendingIntent(context, habitId, todayEpoch, DayStatus.MIN_DONE, 200_000)
                val snoozeLabel = if (isEn) "Snooze 30m" else "Отложить 30м"
                val snoozeIntent = Intent(context, NotificationActionReceiver::class.java).apply {
                    putExtra(ReminderScheduler.EXTRA_HABIT_ID, habitId)
                    putExtra(ReminderScheduler.EXTRA_ACTION_SNOOZE, true)
                }
                val snoozePi = PendingIntent.getBroadcast(
                    context,
                    400_000 + (habitId.toInt() and 0xFFFF),
                    snoozeIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                val subtitle = if (habit.minTargetValue != null || habit.minGoalLabel.isNotBlank()) {
                    val minHint = habit.minGoalLabel.ifBlank {
                        "${habit.minTargetValue?.let { formatClean(it) } ?: ""} ${habit.unit}".trim()
                    }
                    "$defaultPrompt · $minLabel: $minHint"
                } else {
                    defaultPrompt
                }

                val builder = NotificationCompat.Builder(context, ReminderScheduler.CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_stat_notify)
                    .setContentTitle(habit.name)
                    .setContentText(subtitle)
                    .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                    .setAutoCancel(true)
                    .setContentIntent(openPi)
                    .addAction(0, doneLabel, donePi)

                if (habit.minTargetValue != null || habit.minGoalLabel.isNotBlank()) {
                    builder.addAction(0, minLabel, minPi)
                }
                builder.addAction(0, snoozeLabel, snoozePi)

                NotificationManagerCompat.from(context).notify(habitId.toInt(), builder.build())
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun actionPendingIntent(
        context: Context,
        habitId: Long,
        epochDay: Long,
        status: DayStatus,
        offset: Int
    ): PendingIntent {
        val intent = Intent(context, NotificationActionReceiver::class.java).apply {
            putExtra(ReminderScheduler.EXTRA_HABIT_ID, habitId)
            putExtra(ReminderScheduler.EXTRA_EPOCH_DAY, epochDay)
            putExtra(ReminderScheduler.EXTRA_ACTION_STATUS, status.name)
        }
        return PendingIntent.getBroadcast(
            context,
            offset + (habitId.toInt() and 0xFFFF),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun formatClean(v: Double): String =
        if (v % 1.0 == 0.0) v.toLong().toString() else v.toString()
}
