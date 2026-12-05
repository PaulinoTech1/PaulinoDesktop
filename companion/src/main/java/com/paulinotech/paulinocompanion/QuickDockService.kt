package com.paulinotech.paulinocompanion

import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView

/**
 * Opt-in floating edge dock + remote pointer dot rendered on the connected external monitor
 * (requires SYSTEM_ALERT_WINDOW). Lets users pull up Commands, Files, Notes, or Desktop from any app,
 * and shows live cursor position when using Phone Touchpad mode.
 */
class QuickDockService : Service() {
    private var displayWindowManager: WindowManager? = null
    private var dockView: LinearLayout? = null
    private var cursorView: View? = null
    private var cursorParams: WindowManager.LayoutParams? = null
    private var expanded = false
    private var targetDisplayId = 0

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        when (intent?.action) {
            ACTION_STOP -> {
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_MOVE_CURSOR -> {
                val x = intent.getFloatExtra(EXTRA_X, -1f)
                val y = intent.getFloatExtra(EXTRA_Y, -1f)
                if (x >= 0f && y >= 0f) updateCursor(x.toInt(), y.toInt())
                return START_STICKY
            }
            else -> {
                if (dockView == null) attachOverlay()
                return START_STICKY
            }
        }
    }

    override fun onDestroy() {
        removeOverlays()
        instance = null
        super.onDestroy()
    }

    private fun attachOverlay() {
        val monitor = DesktopBridge.connectedMonitor(this)
        val overlayContext = if (monitor != null) {
            targetDisplayId = monitor.displayId
            createDisplayContext(monitor)
        } else {
            targetDisplayId = 0
            this
        }
        val wm = overlayContext.getSystemService(WindowManager::class.java) ?: return
        displayWindowManager = wm
        instance = this

        val container = LinearLayout(overlayContext).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(12, 8, 12, 8)
            background = GradientDrawable().apply {
                setColor(Color.argb(225, 28, 28, 32))
                cornerRadius = 36f
            }
        }

        val actionsContainer = LinearLayout(overlayContext).apply {
            orientation = LinearLayout.HORIZONTAL
            visibility = View.GONE
        }

        fun addChip(label: String, action: GlobalDesktopAction) {
            val chip = TextView(overlayContext).apply {
                text = label
                textSize = 13f
                setTextColor(Color.WHITE)
                setPadding(18, 10, 18, 10)
                setOnClickListener {
                    DesktopBridge.dispatch(applicationContext, action, targetDisplayId)
                    expanded = false
                    actionsContainer.visibility = View.GONE
                }
            }
            actionsContainer.addView(chip)
        }

        addChip("Commands", GlobalDesktopAction.COMMAND_PALETTE)
        addChip("Files", GlobalDesktopAction.FILES_WINDOW)
        addChip("Notes", GlobalDesktopAction.NOTES_WINDOW)
        addChip("Desktop", GlobalDesktopAction.SHOW_DESKTOP)

        val handle = TextView(overlayContext).apply {
            text = "PD"
            textSize = 13f
            setTextColor(Color.rgb(233, 84, 32))
            setPadding(16, 10, 16, 10)
            setOnClickListener {
                expanded = !expanded
                actionsContainer.visibility = if (expanded) View.VISIBLE else View.GONE
            }
        }

        container.addView(handle)
        container.addView(actionsContainer)

        val dockParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.BOTTOM or Gravity.START
            x = 18
            y = 18
        }

        val dot = View(overlayContext).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.rgb(233, 84, 32))
                setStroke(3, Color.WHITE)
            }
            visibility = View.GONE
        }
        val dotParams = WindowManager.LayoutParams(
            24,
            24,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 0
            y = 0
        }

        try {
            wm.addView(container, dockParams)
            wm.addView(dot, dotParams)
            dockView = container
            cursorView = dot
            cursorParams = dotParams
        } catch (_: RuntimeException) {
            stopSelf()
        }
    }

    fun updateCursor(x: Int, y: Int) {
        val wm = displayWindowManager ?: return
        val dot = cursorView ?: return
        val params = cursorParams ?: return
        params.x = (x - 12).coerceAtLeast(0)
        params.y = (y - 12).coerceAtLeast(0)
        if (dot.visibility != View.VISIBLE) dot.visibility = View.VISIBLE
        try {
            wm.updateViewLayout(dot, params)
        } catch (_: RuntimeException) {
            // Overlay detached during display unplug.
        }
    }

    private fun removeOverlays() {
        val wm = displayWindowManager
        if (wm != null) {
            dockView?.let { try { wm.removeView(it) } catch (_: RuntimeException) {} }
            cursorView?.let { try { wm.removeView(it) } catch (_: RuntimeException) {} }
        }
        dockView = null
        cursorView = null
        cursorParams = null
        displayWindowManager = null
    }

    companion object {
        const val ACTION_START = "com.paulinotech.paulinocompanion.ACTION_START_DOCK"
        const val ACTION_STOP = "com.paulinotech.paulinocompanion.ACTION_STOP_DOCK"
        const val ACTION_MOVE_CURSOR = "com.paulinotech.paulinocompanion.ACTION_MOVE_CURSOR"
        const val EXTRA_X = "x"
        const val EXTRA_Y = "y"

        @Volatile
        var instance: QuickDockService? = null
            private set

        val isRunning: Boolean
            get() = instance != null
    }
}
