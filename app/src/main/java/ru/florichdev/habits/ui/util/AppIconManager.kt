package ru.florichdev.habits.ui.util

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import ru.florichdev.habits.domain.model.AppIconStyle

/**
 * Switches launcher icon via Android activity-alias components with Samsung One UI cache-flush support.
 * Passing flag 0 (without DONT_KILL_APP) on the final disable call forces Android's PackageManager
 * and Samsung One UI Home to immediately broadcast ACTION_PACKAGE_CHANGED and recreate the launcher icon.
 */
object AppIconManager {

    fun getActiveIcon(context: Context): AppIconStyle {
        val pm = context.packageManager
        val pkg = context.packageName
        for (style in AppIconStyle.entries) {
            val state = pm.getComponentEnabledSetting(ComponentName(pkg, "$pkg${style.aliasSuffix}"))
            if (state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED) {
                return style
            }
        }
        return AppIconStyle.EXPRESSIVE_2026
    }

    fun applyIcon(context: Context, selected: AppIconStyle) {
        val pm = context.packageManager
        val pkg = context.packageName
        val targetComponent = ComponentName(pkg, "$pkg${selected.aliasSuffix}")

        // 1. Enable target alias first so launcher ALWAYS has an active entry
        val curTargetState = pm.getComponentEnabledSetting(targetComponent)
        if (curTargetState != PackageManager.COMPONENT_ENABLED_STATE_ENABLED) {
            pm.setComponentEnabledSetting(
                targetComponent,
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP
            )
        }

        // 2. Disable all other aliases. On the LAST alias that was active/default, omit DONT_KILL_APP
        // so Samsung One UI Home / Pixel Launcher immediately invalidates its cached shortcut icon.
        val othersToDisable = AppIconStyle.entries
            .filter { it != selected }
            .map { ComponentName(pkg, "$pkg${it.aliasSuffix}") }
            .filter { comp ->
                pm.getComponentEnabledSetting(comp) != PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            }

        othersToDisable.forEachIndexed { idx, comp ->
            val isLast = idx == othersToDisable.lastIndex
            val flags = if (isLast) 0 else PackageManager.DONT_KILL_APP
            pm.setComponentEnabledSetting(
                comp,
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                flags
            )
        }
    }
}
