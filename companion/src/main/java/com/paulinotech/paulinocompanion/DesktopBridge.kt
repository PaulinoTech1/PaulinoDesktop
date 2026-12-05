package com.paulinotech.paulinocompanion

import android.app.ActivityOptions
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.hardware.display.DisplayManager
import android.os.Build
import android.view.Display

/**
 * Bridges Paulino Companion actions into Paulino Desktop on the connected external display (or Display 0 if none).
 */
internal object DesktopBridge {
    const val DESKTOP_PACKAGE = "com.paulinotech.paulinodesktop"
    private const val DESKTOP_MAIN_ACTIVITY = "com.paulinotech.paulinodesktop.MainActivity"
    private const val DESKTOP_SESSION_ACTIVITY = "com.paulinotech.paulinodesktop.SessionEntryActivity"
    private const val DESKTOP_NOTES_ACTIVITY = "com.paulinotech.paulinodesktop.NotesWindowActivity"
    private const val DESKTOP_FILES_ACTIVITY = "com.paulinotech.paulinodesktop.FilesWindowActivity"

    fun connectedMonitor(context: Context): Display? {
        val manager = context.getSystemService(DisplayManager::class.java) ?: return null
        return manager.displays.firstOrNull { display ->
            if (display.displayId == Display.DEFAULT_DISPLAY || display.state == Display.STATE_OFF) {
                false
            } else if (Build.VERSION.SDK_INT >= 31 && display.deviceProductInfo != null) {
                true
            } else {
                val isPrivate = (display.flags and Display.FLAG_PRIVATE) != 0
                val isPresentation = (display.flags and Display.FLAG_PRESENTATION) != 0
                !isPrivate && isPresentation
            }
        }
    }

    fun isDesktopInstalled(context: Context): Boolean = try {
        context.packageManager.getPackageInfo(DESKTOP_PACKAGE, 0)
        true
    } catch (_: RuntimeException) {
        false
    }

    fun dispatch(context: Context, action: GlobalDesktopAction, preferredDisplayId: Int? = null): Boolean {
        val targetDisplayId = preferredDisplayId
            ?.takeIf { it != Display.DEFAULT_DISPLAY }
            ?: connectedMonitor(context)?.displayId
            ?: Display.DEFAULT_DISPLAY

        val intent = when (action) {
            GlobalDesktopAction.NOTES_WINDOW -> Intent().setComponent(ComponentName(DESKTOP_PACKAGE, DESKTOP_NOTES_ACTIVITY))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT)
            GlobalDesktopAction.FILES_WINDOW -> Intent().setComponent(ComponentName(DESKTOP_PACKAGE, DESKTOP_FILES_ACTIVITY))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT)
            GlobalDesktopAction.SHOW_DESKTOP -> Intent().setComponent(ComponentName(DESKTOP_PACKAGE, DESKTOP_MAIN_ACTIVITY))
                .setAction(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_LAUNCHER)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            GlobalDesktopAction.COMMAND_PALETTE,
            GlobalDesktopAction.APP_SWITCHER -> Intent().setComponent(ComponentName(DESKTOP_PACKAGE, DESKTOP_SESSION_ACTIVITY))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                .putExtra("session", action.sessionExtra)
        }

        val options = ActivityOptions.makeBasic()
        if (targetDisplayId != Display.DEFAULT_DISPLAY) {
            options.setLaunchDisplayId(targetDisplayId)
        }
        return try {
            context.startActivity(intent, options.toBundle())
            true
        } catch (_: RuntimeException) {
            try {
                context.startActivity(intent)
                true
            } catch (_: RuntimeException) {
                false
            }
        }
    }
}
