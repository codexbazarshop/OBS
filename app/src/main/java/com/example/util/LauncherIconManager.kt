package com.example.util

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import com.example.data.model.AppIconVariant

/**
 * Switches the visible Android home screen launcher icon at runtime using
 * 9 manifest <activity-alias> entries without killing the active activity.
 * Only called when the user explicitly selects an icon in Settings.
 */
object LauncherIconManager {

    private fun aliasClassName(icon: AppIconVariant): String = when (icon) {
        AppIconVariant.BLUE -> "com.example.MainActivityBlue"
        AppIconVariant.WHITE -> "com.example.MainActivityWhite"
        AppIconVariant.BLACK -> "com.example.MainActivityBlack"
        AppIconVariant.RED -> "com.example.MainActivityRed"
        AppIconVariant.GREEN -> "com.example.MainActivityGreen"
        AppIconVariant.PURPLE -> "com.example.MainActivityPurple"
        AppIconVariant.GOLD -> "com.example.MainActivityGold"
        AppIconVariant.ORANGE -> "com.example.MainActivityOrange"
        AppIconVariant.MATRIX -> "com.example.MainActivityMatrix"
    }

    fun applyLauncherIcon(context: Context, targetIcon: AppIconVariant): Boolean {
        val pm = context.packageManager
        val pkg = context.packageName
        return runCatching {
            val targetComponent = ComponentName(pkg, aliasClassName(targetIcon))
            val currentTargetState = pm.getComponentEnabledSetting(targetComponent)

            // Enable target alias FIRST so the launcher never loses the app shortcut
            if (currentTargetState != PackageManager.COMPONENT_ENABLED_STATE_ENABLED) {
                pm.setComponentEnabledSetting(
                    targetComponent,
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                    PackageManager.DONT_KILL_APP
                )
            }

            // Disable all other launcher aliases quietly
            for (variant in AppIconVariant.entries) {
                if (variant == targetIcon) continue
                val other = ComponentName(pkg, aliasClassName(variant))
                val state = pm.getComponentEnabledSetting(other)
                if (state != PackageManager.COMPONENT_ENABLED_STATE_DISABLED) {
                    pm.setComponentEnabledSetting(
                        other,
                        PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                        PackageManager.DONT_KILL_APP
                    )
                }
            }
            true
        }.getOrDefault(false)
    }
}
