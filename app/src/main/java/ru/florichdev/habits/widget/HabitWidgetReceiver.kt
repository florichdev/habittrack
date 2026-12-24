package ru.florichdev.habits.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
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
import ru.florichdev.habits.domain.model.ThemeMode
import ru.florichdev.habits.ui.components.formatNumClean
import java.util.Locale

enum class WidgetSizeSpec(val layoutRes: Int, val maxRows: Int, val compactHeader: Boolean) {
    COMPACT_2X2(R.layout.widget_habits_compact, 2, true),
    MEDIUM_4X2(R.layout.widget_habits, 5, false),
    LARGE_4X4(R.layout.widget_habits_large, 8, false)
}

/**
 * Medium 4×2 Liquid Glass Home Screen Widget (default provider).
 * Adapts automatically to device Light/Dark theme, AMOLED black, and Liquid Glass intensity.
 */
open class HabitWidgetReceiver(
    private val sizeSpec: WidgetSizeSpec = WidgetSizeSpec.MEDIUM_4X2
) : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        if (appWidgetIds.isEmpty()) return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                updateWidgetsNow(context.applicationContext, appWidgetManager, appWidgetIds, sizeSpec)
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                updateWidgetsNow(context.applicationContext, appWidgetManager, intArrayOf(appWidgetId), sizeSpec)
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_WIDGET_REFRESH) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    updateAllWidgetProviders(context.applicationContext)
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }

    companion object {
        const val ACTION_WIDGET_TOGGLE = "ru.florichdev.habits.ACTION_WIDGET_TOGGLE"
        const val ACTION_WIDGET_REFRESH = "ru.florichdev.habits.ACTION_WIDGET_REFRESH"
        internal const val EXTRA_HABIT_ID = "extra_habit_id"

        private val ROW_IDS = intArrayOf(
            R.id.widget_row_0, R.id.widget_row_1, R.id.widget_row_2, R.id.widget_row_3,
            R.id.widget_row_4, R.id.widget_row_5, R.id.widget_row_6, R.id.widget_row_7
        )
        private val MARK_IDS = intArrayOf(
            R.id.widget_mark_0, R.id.widget_mark_1, R.id.widget_mark_2, R.id.widget_mark_3,
            R.id.widget_mark_4, R.id.widget_mark_5, R.id.widget_mark_6, R.id.widget_mark_7
        )
        private val NAME_IDS = intArrayOf(
            R.id.widget_name_0, R.id.widget_name_1, R.id.widget_name_2, R.id.widget_name_3,
            R.id.widget_name_4, R.id.widget_name_5, R.id.widget_name_6, R.id.widget_name_7
        )
        private val META_IDS = intArrayOf(
            R.id.widget_meta_0, R.id.widget_meta_1, R.id.widget_meta_2, R.id.widget_meta_3,
            R.id.widget_meta_4, R.id.widget_meta_5, R.id.widget_meta_6, R.id.widget_meta_7
        )

        fun requestUpdate(context: Context) {
            val appCtx = context.applicationContext
            CoroutineScope(Dispatchers.IO).launch {
                runCatching { updateAllWidgetProviders(appCtx) }
            }
        }

        private suspend fun updateAllWidgetProviders(context: Context) {
            val mgr = AppWidgetManager.getInstance(context)
            val providers = listOf(
                HabitCompactWidgetReceiver::class.java to WidgetSizeSpec.COMPACT_2X2,
                HabitWidgetReceiver::class.java to WidgetSizeSpec.MEDIUM_4X2,
                HabitLargeWidgetReceiver::class.java to WidgetSizeSpec.LARGE_4X4
            )
            for ((cls, spec) in providers) {
                val ids = mgr.getAppWidgetIds(ComponentName(context, cls))
                if (ids.isNotEmpty()) {
                    updateWidgetsNow(context, mgr, ids, spec)
                }
            }
        }

        private suspend fun updateWidgetsNow(
            context: Context,
            manager: AppWidgetManager,
            widgetIds: IntArray,
            spec: WidgetSizeSpec
        ) {
            val app = context.applicationContext as? HabitsApp ?: return
            val repo = app.container.repository
            val settings = app.container.settingsStore.getCurrent()
            val isRuSys = Locale.getDefault().language in setOf("ru", "uk", "be", "kk")
            val isEn = settings.language == AppLanguage.EN ||
                (settings.language == AppLanguage.SYSTEM && !isRuSys)

            val sysNight = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                Configuration.UI_MODE_NIGHT_YES
            val isDark = when (settings.themeMode) {
                ThemeMode.LIGHT -> false
                ThemeMode.DARK, ThemeMode.AMOLED -> true
                ThemeMode.SYSTEM -> sysNight
            }
            val useGlass = settings.glassIntensity > 0.08f
            val useAmoled = isDark && (settings.amoledBlack || settings.themeMode == ThemeMode.AMOLED)

            val rootBgRes = when {
                useAmoled && !useGlass -> R.drawable.widget_bg_amoled
                useGlass -> R.drawable.widget_bg
                else -> R.drawable.widget_bg_solid
            }
            val rowBgRes = if (useGlass) R.drawable.widget_row_bg else R.drawable.widget_row_bg_solid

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
            val pct = if (rows.isEmpty()) 0 else ((doneCount * 100f) / rows.size).toInt().coerceIn(0, 100)

            val doneColor = if (isDark) 0xFF00C9AE.toInt() else ContextCompat.getColor(context, R.color.widget_done_accent)
            val minColor = if (isDark) 0xFFF59E0B.toInt() else ContextCompat.getColor(context, R.color.widget_min_accent)
            val frozenColor = if (isDark) 0xFF38BDF8.toInt() else ContextCompat.getColor(context, R.color.widget_frozen_accent)
            val idleColor = if (isDark) 0xFF64748B.toInt() else ContextCompat.getColor(context, R.color.widget_idle_icon)
            val titleColor = if (isDark) 0xFFF1F5F9.toInt() else 0xFF0F172A.toInt()
            val mutedColor = if (isDark) 0xFF9EB0C0.toInt() else 0xFF4E6070.toInt()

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
                val rv = RemoteViews(context.packageName, spec.layoutRes)
                rv.setInt(R.id.widget_root, "setBackgroundResource", rootBgRes)

                val titleStr = when {
                    spec.compactHeader && isEn -> "Habits"
                    spec.compactHeader -> "Привычки"
                    isEn -> "Today's Habits"
                    else -> "Привычки на сегодня"
                }
                val counterStr = if (spec.compactHeader) "$doneCount/${rows.size}" else "$doneCount / ${rows.size}"
                rv.setTextViewText(R.id.widget_title, titleStr)
                rv.setTextColor(R.id.widget_title, titleColor)
                rv.setTextViewText(R.id.widget_counter, counterStr)
                rv.setProgressBar(R.id.widget_progress, 100, pct, false)
                rv.setOnClickPendingIntent(R.id.widget_header, openAppPending)
                rv.setOnClickPendingIntent(R.id.widget_empty, openAppPending)

                if (rows.isEmpty()) {
                    rv.setViewVisibility(R.id.widget_empty, View.VISIBLE)
                    rv.setTextColor(R.id.widget_empty, mutedColor)
                    rv.setTextViewText(
                        R.id.widget_empty,
                        if (isEn) "No habits for today — tap to add" else "На сегодня привычек нет — нажмите, чтобы добавить"
                    )
                    for (i in 0 until spec.maxRows) {
                        rv.setViewVisibility(ROW_IDS[i], View.GONE)
                    }
                } else {
                    rv.setViewVisibility(R.id.widget_empty, View.GONE)
                    val visible = rows.take(spec.maxRows)
                    for (i in 0 until spec.maxRows) {
                        if (i < visible.size) {
                            val (habit, status, value) = visible[i]
                            rv.setViewVisibility(ROW_IDS[i], View.VISIBLE)
                            rv.setInt(ROW_IDS[i], "setBackgroundResource", rowBgRes)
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
                            rv.setTextColor(META_IDS[i], mutedColor)

                            val toggleIntent = Intent(context, WidgetActionReceiver::class.java).apply {
                                action = ACTION_WIDGET_TOGGLE
                                putExtra(EXTRA_HABIT_ID, habit.id)
                            }
                            val reqCode = ((habit.id.toInt() and 0xFFFF) * 31) + (spec.ordinal * 17) + i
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

/** Non-exported receiver for widget row toggle clicks (prevents spoofing from external apps). */
class WidgetActionReceiver : android.content.BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != HabitWidgetReceiver.ACTION_WIDGET_TOGGLE) return
        val habitId = intent.getLongExtra(HabitWidgetReceiver.EXTRA_HABIT_ID, -1L)
        if (habitId <= 0L) return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as? HabitsApp ?: return@launch
                val settings = app.container.settingsStore.getCurrent()
                val todayEpoch = LogicalClock.logicalToday(settings.dayCutoffHour).toEpochDay()
                app.container.repository.quickTapDay(habitId, todayEpoch)
            } finally {
                pendingResult.finish()
            }
        }
    }
}

/** Compact 2×2 Liquid Glass Home Screen Widget. */
class HabitCompactWidgetReceiver : HabitWidgetReceiver(WidgetSizeSpec.COMPACT_2X2)

/** Spacious 4×4 Liquid Glass Home Screen Widget (up to 8 habits). */
class HabitLargeWidgetReceiver : HabitWidgetReceiver(WidgetSizeSpec.LARGE_4X4)
