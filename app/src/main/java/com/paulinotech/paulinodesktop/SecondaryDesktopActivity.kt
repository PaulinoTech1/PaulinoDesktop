package com.paulinotech.paulinodesktop

import android.app.ActivityOptions
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.Display
import androidx.activity.ComponentActivity

/**
 * Optional SECONDARY_HOME entry point for external displays.
 * Disabled in the manifest by default and toggled via [SecondaryHomeToggle].
 * When Android brings up secondary home on a connected monitor, this forwards directly into
 * [MainActivity] on the same display ID so the user stays inside Paulino Desktop.
 */
class SecondaryDesktopActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        forwardToDesktop()
        finish()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        forwardToDesktop()
        finish()
    }

    @Suppress("DEPRECATION")
    private fun currentDisplayId(): Int =
        PlatformGuards.displayId(
            Build.VERSION.SDK_INT,
            if (Build.VERSION.SDK_INT >= 30) display?.displayId else null,
            windowManager.defaultDisplay.displayId
        )

    private fun forwardToDesktop() {
        val displayId = currentDisplayId()
        val launch = Intent(this, MainActivity::class.java)
            .setAction(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LAUNCHER)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            .putExtra(DisplayHandoff.EXTRA_SELF_MOVE, true)
        if (SecondaryHomePolicy.shouldForwardToDesktop(displayId, mirroring = false)) {
            DisplayHandoff.movedTo = displayId
            val options = ActivityOptions.makeBasic().setLaunchDisplayId(displayId)
            try {
                startActivity(launch, options.toBundle())
                return
            } catch (_: RuntimeException) {
                // Fall back to default launch below if display options are rejected.
            }
        }
        try {
            startActivity(launch)
        } catch (_: RuntimeException) {
            // Ignore if system blocks launch during teardown.
        }
    }
}
