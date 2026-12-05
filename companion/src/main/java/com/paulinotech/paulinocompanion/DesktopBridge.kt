package com.paulinotech.paulinocompanion

import android.app.ActivityOptions
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Point
import android.hardware.display.DisplayManager
import android.os.Build
import android.view.Display
import android.view.WindowManager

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
        val candidates = manager.displays.filter { display ->
            display.displayId != Display.DEFAULT_DISPLAY && display.state != Display.STATE_OFF
        }
        if (candidates.isEmpty()) return null
        // 1. Prefer a display reporting EDID product info (API 31+ USB-C/HDMI monitors).
        if (Build.VERSION.SDK_INT >= 31) {
            candidates.firstOrNull { it.deviceProductInfo != null }?.let { return it }
        }
        // 2. Fallback: non-private presentation display (API 29-30 or generic USB-C/DisplayLink hubs).
        candidates.firstOrNull { display ->
            val isPrivate = (display.flags and Display.FLAG_PRIVATE) != 0
            val isPresentation = (display.flags and Display.FLAG_PRESENTATION) != 0
            !isPrivate && isPresentation
        }?.let { return it }
        // 3. Final fallback: any non-private external display.
        return candidates.firstOrNull { (it.flags and Display.FLAG_PRIVATE) == 0 }
    }

    @Suppress("DEPRECATION")
    fun displaySize(context: Context, display: Display): Pair<Int, Int> {
        if (Build.VERSION.SDK_INT >= 30) {
            try {
                // A plain display context created from an Activity still reports the Activity's window
                // metrics (the phone), so bind a window context to the monitor before measuring it.
                val windowContext = context.createDisplayContext(display)
                    .createWindowContext(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, null)
                val wm = windowContext.getSystemService(WindowManager::class.java)
                val bounds = wm?.maximumWindowMetrics?.bounds
                if (bounds != null && bounds.width() > 0 && bounds.height() > 0) {
                    return bounds.width() to bounds.height()
                }
            } catch (_: RuntimeException) {
                // Fall back to getRealSize below.
            }
        }
        val size = Point()
        display.getRealSize(size)
        return size.x.coerceAtLeast(1) to size.y.coerceAtLeast(1)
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

        // Prefer AccessibilityService context when launching from a background overlay so Android 14+ BAL allows it.
        val launcherContext: Context = GlobalShortcutService.instance ?: context
        val options = ActivityOptions.makeBasic()
        if (targetDisplayId != Display.DEFAULT_DISPLAY) {
            options.setLaunchDisplayId(targetDisplayId)
        }
        return try {
            launcherContext.startActivity(intent, options.toBundle())
            true
        } catch (_: RuntimeException) {
            try {
                launcherContext.startActivity(intent)
                true
            } catch (_: RuntimeException) {
                false
            }
        }
    }
}
