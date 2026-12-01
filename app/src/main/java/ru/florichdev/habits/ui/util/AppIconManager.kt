package ru.florichdev.habits.ui.util

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import ru.florichdev.habits.domain.model.AppIconStyle

/**
 * Switches launcher icon seamlessly via Android activity-alias components (TikTokYou style).
 * Enables target alias BEFORE disabling previous ones so launcher never loses the app entry.
 */
object AppIconManager {

    fun applyIcon(context: Context, selected: AppIconStyle) {
        val pm = context.packageManager
        val pkg = context.packageName

        // 1. Enable chosen alias first
        val targetComponent = ComponentName(pkg, "$pkg${selected.aliasSuffix}")
        pm.setComponentEnabledSetting(
            targetComponent,
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
            PackageManager.DONT_KILL_APP
        )

        // 2. Disable all other aliases
        AppIconStyle.entries
            .filter { it != selected }
            .forEach { other ->
                val comp = ComponentName(pkg, "$pkg${other.aliasSuffix}")
                pm.setComponentEnabledSetting(
                    comp,
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP
                )
            }
    }
}

