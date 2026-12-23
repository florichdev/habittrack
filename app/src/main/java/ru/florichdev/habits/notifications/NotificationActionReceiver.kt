package ru.florichdev.habits.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import ru.florichdev.habits.HabitsApp
import ru.florichdev.habits.domain.model.DayStatus

/**
 * Marks habit DONE or MIN_DONE directly from the Android notification shade
 * without launching MainActivity, updating Room DB and Glance Home Widget atomically.
 */
class NotificationActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val habitId = intent.getLongExtra(ReminderScheduler.EXTRA_HABIT_ID, -1L)
        if (habitId <= 0L) return

        if (intent.getBooleanExtra(ReminderScheduler.EXTRA_ACTION_SNOOZE, false)) {
            NotificationManagerCompat.from(context).cancel(habitId.toInt())
            ReminderScheduler.scheduleSnooze(context, habitId, delayMinutes = 30)
            return
        }

        val epochDay = intent.getLongExtra(ReminderScheduler.EXTRA_EPOCH_DAY, -1L)
        val statusName = intent.getStringExtra(ReminderScheduler.EXTRA_ACTION_STATUS) ?: return
        if (epochDay <= 0L) return

        val status = runCatching { DayStatus.valueOf(statusName) }.getOrNull() ?: return
        NotificationManagerCompat.from(context).cancel(habitId.toInt())

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as? HabitsApp ?: return@launch
                app.container.repository.setDayStatus(
                    habitId = habitId,
                    epochDay = epochDay,
                    status = status
                )
            } finally {
                pendingResult.finish()
            }
        }
    }
}

