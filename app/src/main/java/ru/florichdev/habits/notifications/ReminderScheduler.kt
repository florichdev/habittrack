package ru.florichdev.habits.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import ru.florichdev.habits.domain.model.Habit
import java.util.Calendar

object ReminderScheduler {

    const val CHANNEL_ID = "habit_reminders_v1"
    const val EXTRA_HABIT_ID = "extra_habit_id"
    const val EXTRA_EPOCH_DAY = "extra_epoch_day"
    const val EXTRA_ACTION_STATUS = "extra_action_status"
    const val EXTRA_ACTION_SNOOZE = "extra_action_snooze"
    const val EXTRA_ONE_SHOT_SNOOZE = "extra_one_shot_snooze"

    fun schedule(context: Context, habit: Habit, forceNextDay: Boolean = false) {
        val hour = habit.reminderHour ?: return
        val minute = habit.reminderMinute ?: return
        if (habit.archived) {
            cancel(context, habit.id)
            return
        }

        val now = Calendar.getInstance()
        val next = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            // 60-second safety buffer prevents duplicate alerts if Doze delivers an alarm slightly early
            if (forceNextDay || timeInMillis <= now.timeInMillis + 60_000L) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pi = reminderPendingIntent(context, habit.id)
        try {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.timeInMillis, pi)
        } catch (_: SecurityException) {
            am.set(AlarmManager.RTC_WAKEUP, next.timeInMillis, pi)
        }
    }

    fun cancel(context: Context, habitId: Long) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        am.cancel(reminderPendingIntent(context, habitId))
    }

    fun scheduleSnooze(context: Context, habitId: Long, delayMinutes: Int = 30) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val triggerAt = System.currentTimeMillis() + delayMinutes * 60_000L
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(EXTRA_HABIT_ID, habitId)
            putExtra(EXTRA_ONE_SHOT_SNOOZE, true)
        }
        val reqCode = 300_000 + (habitId.toInt() and 0xFFFF)
        val pi = PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        try {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        } catch (_: SecurityException) {
            am.set(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        }
    }

    private fun reminderPendingIntent(context: Context, habitId: Long): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(EXTRA_HABIT_ID, habitId)
        }
        val reqCode = (habitId.toInt() and 0x7FFFFFFF)
        return PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
