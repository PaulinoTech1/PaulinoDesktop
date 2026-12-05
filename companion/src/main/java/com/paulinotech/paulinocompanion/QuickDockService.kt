package com.paulinotech.paulinocompanion

import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.view.Display
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView

/**
 * Opt-in floating edge dock + remote pointer dot rendered on the connected external monitor
 * (requires SYSTEM_ALERT_WINDOW). Uses API 30+ createWindowContext(TYPE_APPLICATION_OVERLAY)
 * so external-display overlays attach cleanly on Pixel Android 14-17, and automatically re-attaches
 * when a monitor is plugged in or unplugged.
 */
class QuickDockService : Service() {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var displayManager: DisplayManager? = null
    private var displayWindowManager: WindowManager? = null
    private var dockView: LinearLayout? = null
    private var cursorView: View? = null
    private var cursorParams: WindowManager.LayoutParams? = null
    private var expanded = false
    private var attachedDisplayId: Int = -1

    private val displayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) {
            mainHandler.post { reattachForCurrentMonitor() }
        }

        override fun onDisplayRemoved(displayId: Int) {
            mainHandler.post { reattachForCurrentMonitor() }
        }

        override fun onDisplayChanged(displayId: Int) = Unit
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        displayManager = getSystemService(DisplayManager::class.java)
        displayManager?.registerDisplayListener(displayListener, mainHandler)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!Settings.canDrawOverlays(this)) {
            lastError = "Display over other apps permission is not granted."
            stopSelf()
            return START_NOT_STICKY
        }
        when (intent?.action) {
            ACTION_STOP -> {
                lastError = null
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
                reattachForCurrentMonitor()
                return START_STICKY
            }
        }
    }

    override fun onDestroy() {
        displayManager?.unregisterDisplayListener(displayListener)
        removeOverlays()
        if (instance === this) instance = null
        super.onDestroy()
    }

    private fun reattachForCurrentMonitor() {
        val monitor = DesktopBridge.connectedMonitor(this)
        val desiredDisplayId = monitor?.displayId ?: Display.DEFAULT_DISPLAY
        if (dockView != null && attachedDisplayId == desiredDisplayId) return
        removeOverlays()
        attachOverlay(monitor)
    }

    private fun overlayContextFor(monitor: Display?): Context {
        // A Service context has no display, so createWindowContext on it throws. Always bind to an
        // explicit display first: the monitor, or the phone's built-in screen when none is connected.
        val display = monitor ?: displayManager?.getDisplay(Display.DEFAULT_DISPLAY)
        val base = if (display != null) createDisplayContext(display) else this
        return if (Build.VERSION.SDK_INT >= 30) {
            base.createWindowContext(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, null)
        } else {
            base
        }
    }

    private fun attachOverlay(monitor: Display?) {
        val targetId = monitor?.displayId ?: Display.DEFAULT_DISPLAY
        val overlayContext = try {
            overlayContextFor(monitor)
        } catch (error: RuntimeException) {
            lastError = "Could not create overlay context for display #$targetId: ${error.message ?: error.javaClass.simpleName}"
            stopSelf()
            return
        }
        val wm = overlayContext.getSystemService(WindowManager::class.java)
        if (wm == null) {
            lastError = "WindowManager unavailable for display #$targetId."
            stopSelf()
            return
        }

        val container = LinearLayout(overlayContext).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(12, 8, 12, 8)
            background = GradientDrawable().apply {
                setColor(Color.argb(230, 28, 28, 32))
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
                    DesktopBridge.dispatch(applicationContext, action, targetId)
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
            displayWindowManager = wm
            dockView = container
            cursorView = dot
            cursorParams = dotParams
            attachedDisplayId = targetId
            lastError = null
            instance = this
        } catch (error: RuntimeException) {
            lastError = "Overlay blocked on display #$targetId: ${error.message ?: error.javaClass.simpleName}"
            removeOverlays()
            stopSelf()
        }
    }

    fun updateCursor(x: Int, y: Int) {
        mainHandler.post {
            val wm = displayWindowManager ?: return@post
            val dot = cursorView ?: return@post
            val params = cursorParams ?: return@post
            params.x = (x - 12).coerceAtLeast(0)
            params.y = (y - 12).coerceAtLeast(0)
            if (dot.visibility != View.VISIBLE) dot.visibility = View.VISIBLE
            try {
                wm.updateViewLayout(dot, params)
            } catch (_: RuntimeException) {
                // Overlay detached during display unplug.
            }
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
        attachedDisplayId = -1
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

        @Volatile
        var lastError: String? = null
            private set

        val isRunning: Boolean
            get() = instance != null
    }
}
