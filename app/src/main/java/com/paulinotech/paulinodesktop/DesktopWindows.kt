package com.paulinotech.paulinodesktop

import android.app.Activity
import android.app.ActivityOptions
import android.content.Intent
import android.graphics.Rect
import android.view.Display

internal enum class ToolWindowKind {
    NOTES,
    FILES,
    TOUCHPAD_COMPANION
}

/**
 * Pure routing policy for launching built-in tools as independent multi-window Activities
 * and launching the Phone Touchpad companion onto Display 0 while the desktop runs on a monitor.
 */
internal object DesktopWindowsPolicy {
    fun targetDisplayFor(kind: ToolWindowKind, desktopDisplayId: Int, connectedMonitorId: Int?, mirroring: Boolean): Int =
        when (kind) {
            ToolWindowKind.TOUCHPAD_COMPANION -> Display.DEFAULT_DISPLAY
            ToolWindowKind.NOTES, ToolWindowKind.FILES -> {
                if (mirroring) desktopDisplayId
                else connectedMonitorId ?: desktopDisplayId
            }
        }

    fun defaultSnapFor(kind: ToolWindowKind): WindowSnap = when (kind) {
        ToolWindowKind.NOTES -> WindowSnap.RIGHT_HALF
        ToolWindowKind.FILES -> WindowSnap.LEFT_HALF
        ToolWindowKind.TOUCHPAD_COMPANION -> WindowSnap.FULLSCREEN
    }
}

internal object DesktopWindows {
    const val EXTRA_FOLDER_URI = "com.paulinotech.paulinodesktop.EXTRA_FOLDER_URI"
    const val EXTRA_FOLDER_NAME = "com.paulinotech.paulinodesktop.EXTRA_FOLDER_NAME"
    const val EXTRA_NOTE_ID = "com.paulinotech.paulinodesktop.EXTRA_NOTE_ID"

    fun openNotesWindow(
        host: Activity,
        targetDisplayId: Int,
        bounds: Rect?,
        selectedNoteId: String? = null
    ): Boolean {
        val intent = Intent(host, NotesWindowActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT)
        if (!selectedNoteId.isNullOrBlank()) intent.putExtra(EXTRA_NOTE_ID, selectedNoteId)
        return launchWithOptions(host, intent, targetDisplayId, bounds)
    }

    fun openFilesWindow(
        host: Activity,
        targetDisplayId: Int,
        bounds: Rect?,
        folderUri: String? = null,
        folderName: String? = null
    ): Boolean {
        val intent = Intent(host, FilesWindowActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT)
        if (!folderUri.isNullOrBlank()) intent.putExtra(EXTRA_FOLDER_URI, folderUri)
        if (!folderName.isNullOrBlank()) intent.putExtra(EXTRA_FOLDER_NAME, folderName)
        return launchWithOptions(host, intent, targetDisplayId, bounds)
    }

    fun openCompanionTouchpad(host: Activity, monitorDisplayId: Int?): Boolean {
        val intent = Intent(CompanionEcosystem.ACTION_OPEN_TOUCHPAD)
            .setPackage(CompanionEcosystem.COMPANION_PACKAGE)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (monitorDisplayId != null && monitorDisplayId != Display.DEFAULT_DISPLAY) {
            intent.putExtra(CompanionEcosystem.EXTRA_TARGET_DISPLAY_ID, monitorDisplayId)
        }
        val options = ActivityOptions.makeBasic().setLaunchDisplayId(Display.DEFAULT_DISPLAY)
        return try {
            host.startActivity(intent, options.toBundle())
            true
        } catch (_: RuntimeException) {
            false
        }
    }

    private fun launchWithOptions(
        host: Activity,
        intent: Intent,
        targetDisplayId: Int,
        bounds: Rect?
    ): Boolean {
        val options = ActivityOptions.makeBasic()
        if (targetDisplayId != Display.DEFAULT_DISPLAY) {
            options.setLaunchDisplayId(targetDisplayId)
            if (bounds != null) options.setLaunchBounds(bounds)
        }
        return try {
            host.startActivity(intent, options.toBundle())
            true
        } catch (_: RuntimeException) {
            try {
                host.startActivity(intent)
                true
            } catch (_: RuntimeException) {
                false
            }
        }
    }
}
