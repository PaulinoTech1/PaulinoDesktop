package com.paulinotech.paulinocompanion

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.os.Build
import android.os.SystemClock
import android.view.Display
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent

/**
 * Opt-in privacy-first AccessibilityService for Paulino Companion.
 * - Never reads screen text or window hierarchies (canRetrieveWindowContent="false").
 * - Intercepts global hardware keyboard shortcuts (Ctrl+Space, Alt+Tab, Meta+E/N/D) from any app.
 * - Injects tap, long-press (right-click fallback), and two-finger scroll gestures onto the external display
 *   for Phone Touchpad mode.
 */
class GlobalShortcutService : AccessibilityService() {
    private var lastTriggerMs: Long = 0L

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        lastGestureError = null
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Intentionally unused: this service does not inspect screen content.
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        if (instance === this) instance = null
        super.onDestroy()
    }

    override fun onKeyEvent(event: KeyEvent): Boolean {
        val action = GlobalShortcutPolicy.match(
            keyCode = event.keyCode,
            isCtrlPressed = event.isCtrlPressed,
            isAltPressed = event.isAltPressed,
            isMetaPressed = event.isMetaPressed,
            isKeyDown = event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0
        ) ?: return false

        val now = SystemClock.uptimeMillis()
        if (!GlobalShortcutPolicy.shouldTrigger(lastTriggerMs, now)) return true
        lastTriggerMs = now
        DesktopBridge.dispatch(this, action)
        return true
    }

    fun performTap(displayId: Int, x: Float, y: Float, durationMs: Long = 45L): Boolean {
        val path = Path().apply { moveTo(x, y) }
        val stroke = GestureDescription.StrokeDescription(path, 0L, durationMs)
        return dispatchOnDisplay(displayId, stroke)
    }

    fun performLongPress(displayId: Int, x: Float, y: Float): Boolean =
        performTap(displayId, x, y, durationMs = 520L)

    internal fun performScroll(displayId: Int, vector: ScrollVector): Boolean {
        val path = Path().apply {
            moveTo(vector.startX, vector.startY)
            lineTo(vector.endX, vector.endY)
        }
        val stroke = GestureDescription.StrokeDescription(path, 0L, 140L)
        return dispatchOnDisplay(displayId, stroke)
    }

    fun performBack(): Boolean = performGlobalAction(GLOBAL_ACTION_BACK)

    private fun dispatchOnDisplay(displayId: Int, stroke: GestureDescription.StrokeDescription): Boolean {
        val builder = GestureDescription.Builder().addStroke(stroke)
        if (Build.VERSION.SDK_INT >= 30 && displayId != Display.DEFAULT_DISPLAY) {
            builder.setDisplayId(displayId)
        }
        return try {
            val accepted = dispatchGesture(builder.build(), null, null)
            lastGestureError = if (accepted) null else "Android rejected gesture on display #$displayId"
            accepted
        } catch (error: RuntimeException) {
            lastGestureError = error.message ?: error.javaClass.simpleName
            false
        }
    }

    companion object {
        @Volatile
        var instance: GlobalShortcutService? = null
            private set

        @Volatile
        var lastGestureError: String? = null
            private set

        val isConnected: Boolean
            get() = instance != null
    }
}
