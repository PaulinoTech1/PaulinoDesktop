package com.paulinotech.paulinodesktop

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager

/**
 * Pure policy for the optional SECONDARY_HOME external-display desktop shell.
 * Kept disabled by default so Paulino Desktop never takes over an external display until the user opts in.
 */
internal object SecondaryHomePolicy {
    const val SETTINGS_BLURB =
        "Optional. Anchors Paulino Desktop as the home shell on external monitors (SECONDARY_HOME) so pressing Home or closing an app returns here instead of Android's stock desktop. Your phone's home screen never changes."

    fun shouldForwardToDesktop(displayId: Int, mirroring: Boolean): Boolean =
        displayId != 0 && !mirroring

    fun statusLabel(enabled: Boolean): String =
        if (enabled) "External display home: On" else "Enable external display home"
}

internal object SecondaryHomeToggle {
    private fun component(context: Context): ComponentName =
        ComponentName(context, SecondaryDesktopActivity::class.java)

    fun isEnabled(context: Context): Boolean {
        val state = context.packageManager.getComponentEnabledSetting(component(context))
        return state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED
    }

    fun setEnabled(context: Context, enabled: Boolean): Boolean = try {
        val next = if (enabled) {
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        } else {
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        }
        context.packageManager.setComponentEnabledSetting(
            component(context),
            next,
            PackageManager.DONT_KILL_APP
        )
        true
    } catch (_: RuntimeException) {
        false
    }
}
