package ru.florichdev.habits.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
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
import ru.florichdev.habits.domain.model.HabitType
import ru.florichdev.habits.ui.components.formatNumClean
import java.util.Locale

/**
 * Rock-solid native AppWidgetProvider using Material You adaptive RemoteViews.
 * Avoids WorkManager/Glance launcher incompatibilities while delivering instant 1-tap check-offs.
 */
class HabitWidgetReceiver : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        if (appWidgetIds.isEmpty()) return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                updateWidgetsNow(context.applicationContext, appWidgetManager, appWidgetIds)
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_WIDGET_TOGGLE -> {
                val habitId = intent.getLongExtra(EXTRA_HABIT_ID, -1L)
                val epochDay = intent.getLongExtra(EXTRA_EPOCH_DAY, -1L)
                if (habitId <= 0L || epochDay <= 0L) return
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val app = context.applicationContext as? HabitsApp ?: return@launch
                        app.container.repository.quickTapDay(habitId, epochDay)
                        val mgr = AppWidgetManager.getInstance(context.applicationContext)
                        val ids = mgr.getAppWidgetIds(
                            ComponentName(context.applicationContext, HabitWidgetReceiver::class.java)
                        )
                        if (ids.isNotEmpty()) {
                            updateWidgetsNow(context.applicationContext, mgr, ids)
                        }
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
            ACTION_WIDGET_REFRESH -> {
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val mgr = AppWidgetManager.getInstance(context.applicationContext)
                        val ids = mgr.getAppWidgetIds(
                            ComponentName(context.applicationContext, HabitWidgetReceiver::class.java)
                        )
                        if (ids.isNotEmpty()) {
                            updateWidgetsNow(context.applicationContext, mgr, ids)
                        }
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
        }
    }

    companion object {
        const val ACTION_WIDGET_TOGGLE = "ru.florichdev.habits.ACTION_WIDGET_TOGGLE"
        const val ACTION_WIDGET_REFRESH = "ru.florichdev.habits.ACTION_WIDGET_REFRESH"
        private const val EXTRA_HABIT_ID = "extra_habit_id"
        private const val EXTRA_EPOCH_DAY = "extra_epoch_day"

        private val ROW_IDS = intArrayOf(
            R.id.widget_row_0, R.id.widget_row_1, R.id.widget_row_2, R.id.widget_row_3, R.id.widget_row_4
        )
        private val MARK_IDS = intArrayOf(
            R.id.widget_mark_0, R.id.widget_mark_1, R.id.widget_mark_2, R.id.widget_mark_3, R.id.widget_mark_4
        )
        private val NAME_IDS = intArrayOf(
            R.id.widget_name_0, R.id.widget_name_1, R.id.widget_name_2, R.id.widget_name_3, R.id.widget_name_4
        )
        private val META_IDS = intArrayOf(
            R.id.widget_meta_0, R.id.widget_meta_1, R.id.widget_meta_2, R.id.widget_meta_3, R.id.widget_meta_4
        )

        fun requestUpdate(context: Context) {
            val appCtx = context.applicationContext
            CoroutineScope(Dispatchers.IO).launch {
                runCatching {
                    val mgr = AppWidgetManager.getInstance(appCtx)
                    val ids = mgr.getAppWidgetIds(ComponentName(appCtx, HabitWidgetReceiver::class.java))
                    if (ids.isNotEmpty()) {
                        updateWidgetsNow(appCtx, mgr, ids)
                    }
                }
            }
        }

        private suspend fun updateWidgetsNow(
            context: Context,
            manager: AppWidgetManager,
            widgetIds: IntArray
        ) {
            val app = context.applicationContext as? HabitsApp ?: return
            val repo = app.container.repository
            val settings = app.container.settingsStore.getCurrent()
            val isEn = settings.language == AppLanguage.EN ||
                (settings.language == AppLanguage.SYSTEM && Locale.getDefault().language == "en")

            val today = LogicalClock.logicalToday(settings.dayCutoffHour)
            val todayEpoch = today.toEpochDay()
            val scheduledHabits = repo.getActiveHabits().filter { ScheduleEvaluator.isScheduledOn(it, today) }
            val entries = repo.getEntriesForDay(todayEpoch).associateBy { it.habitId }
            val pauses = repo.getAllPauses()

            val rows = scheduledHabits.map { h ->
                val e = entries[h.id]
                val status = ScheduleEvaluator.resolveDayStatus(h, todayEpoch, e, pauses)
                Triple(h, status, e?.value ?: 0.0)
            }
            val doneCount = rows.count { it.second == DayStatus.DONE || it.second == DayStatus.MIN_DONE }

            val doneColor = ContextCompat.getColor(context, R.color.widget_done_accent)
            val minColor = ContextCompat.getColor(context, R.color.widget_min_accent)
            val frozenColor = ContextCompat.getColor(context, R.color.widget_frozen_accent)
            val idleColor = ContextCompat.getColor(context, R.color.widget_idle_icon)
            val titleColor = ContextCompat.getColor(context, R.color.widget_title_text)
            val mutedColor = ContextCompat.getColor(context, R.color.widget_subtitle_text)

            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openAppPending = PendingIntent.getActivity(
                context,
                9001,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            for (widgetId in widgetIds) {
                val rv = RemoteViews(context.packageName, R.layout.widget_habits)
                rv.setTextViewText(R.id.widget_title, if (isEn) "Today's Habits" else "Привычки на сегодня")
                rv.setTextViewText(R.id.widget_counter, "$doneCount / ${rows.size}")
                rv.setOnClickPendingIntent(R.id.widget_header, openAppPending)
                rv.setOnClickPendingIntent(R.id.widget_empty, openAppPending)

                if (rows.isEmpty()) {
                    rv.setViewVisibility(R.id.widget_empty, View.VISIBLE)
                    rv.setTextViewText(
                        R.id.widget_empty,
                        if (isEn) "No habits for today — tap to add" else "На сегодня привычек нет — нажмите, чтобы добавить"
                    )
                    for (i in 0 until ROW_IDS.size) {
                        rv.setViewVisibility(ROW_IDS[i], View.GONE)
                    }
                } else {
                    rv.setViewVisibility(R.id.widget_empty, View.GONE)
                    val visible = rows.take(ROW_IDS.size)
                    for (i in 0 until ROW_IDS.size) {
                        if (i < visible.size) {
                            val (habit, status, value) = visible[i]
                            rv.setViewVisibility(ROW_IDS[i], View.VISIBLE)
                            val (mark, markColor) = when (status) {
                                DayStatus.DONE -> "✓" to doneColor
                                DayStatus.MIN_DONE -> "½" to minColor
                                DayStatus.FROZEN -> "‖" to frozenColor
                                DayStatus.MISSED -> "×" to mutedColor
                                DayStatus.NONE -> "○" to idleColor
                            }
                            rv.setTextViewText(MARK_IDS[i], mark)
                            rv.setTextColor(MARK_IDS[i], markColor)
                            rv.setTextViewText(NAME_IDS[i], habit.name)
                            rv.setTextColor(NAME_IDS[i], if (status == DayStatus.DONE) mutedColor else titleColor)

                            val meta = if (habit.type == HabitType.NUMERIC) {
                                "${formatNumClean(value)}/${formatNumClean(habit.targetValue)}"
                            } else ""
                            rv.setTextViewText(META_IDS[i], meta)

                            val toggleIntent = Intent(context, HabitWidgetReceiver::class.java).apply {
                                action = ACTION_WIDGET_TOGGLE
                                putExtra(EXTRA_HABIT_ID, habit.id)
                                putExtra(EXTRA_EPOCH_DAY, todayEpoch)
                            }
                            val reqCode = ((habit.id.toInt() and 0xFFFF) * 31) + i
                            val togglePending = PendingIntent.getBroadcast(
                                context,
                                reqCode,
                                toggleIntent,
                                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                            )
                            rv.setOnClickPendingIntent(ROW_IDS[i], togglePending)
                        } else {
                            rv.setViewVisibility(ROW_IDS[i], View.GONE)
                        }
                    }
                }
                manager.updateAppWidget(widgetId, rv)
            }
        }
    }
}
