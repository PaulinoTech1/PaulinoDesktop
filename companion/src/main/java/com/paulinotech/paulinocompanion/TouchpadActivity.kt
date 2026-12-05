package com.paulinotech.paulinocompanion

import android.app.ActivityOptions
import android.content.Intent
import android.hardware.display.DisplayManager
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Display
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.hypot

/**
 * Display-0 Phone Touchpad & Quick-Launch Deck for Paulino Desktop.
 * Tracks external display plug/unplug in real time via DisplayManager.DisplayListener,
 * surfaces exact Pixel permission/overlay diagnostics, and keeps itself on the phone screen.
 */
class TouchpadActivity : ComponentActivity() {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var displayManager: DisplayManager? = null

    private var monitorId by mutableIntStateOf(Display.DEFAULT_DISPLAY)
    private var monitorWidth by mutableIntStateOf(1920)
    private var monitorHeight by mutableIntStateOf(1080)
    private var onExternalDisplay by mutableStateOf(false)
    private var pointer by mutableStateOf(TouchpadEngine.centerOf(1920, 1080))
    private var sensitivity by mutableFloatStateOf(TouchpadEngine.DEFAULT_SENSITIVITY)
    private var statusText by mutableStateOf("Ready")
    private var diagnosticError by mutableStateOf<String?>(null)
    private var accessibilityConnected by mutableStateOf(false)
    private var dockRunning by mutableStateOf(false)
    private var desktopInstalled by mutableStateOf(false)

    private val displayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) {
            mainHandler.post { refreshConnectionState() }
        }

        override fun onDisplayRemoved(displayId: Int) {
            mainHandler.post { refreshConnectionState() }
        }

        override fun onDisplayChanged(displayId: Int) {
            mainHandler.post { refreshConnectionState() }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        displayManager = getSystemService(DisplayManager::class.java)
        refreshConnectionState()

        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color(0xFF141418),
                    contentColor = MaterialTheme.colorScheme.onSurface
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Paulino Companion",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                                val monitorLabel = if (monitorId != Display.DEFAULT_DISPLAY) {
                                    "Monitor #$monitorId (${monitorWidth}x${monitorHeight})"
                                } else {
                                    "No external monitor detected (targeting phone)"
                                }
                                Text(
                                    "$monitorLabel · $statusText",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            OutlinedButton(onClick = { refreshConnectionState() }) { Text("Refresh") }
                        }

                        if (onExternalDisplay) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFF3A241A),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "Touchpad opened on the monitor instead of the phone.",
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Button(onClick = { moveTouchpadToPhone() }) { Text("Move to phone") }
                                }
                            }
                        }

                        diagnosticError?.let { err ->
                            Text(
                                err,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFFF8A65)
                            )
                        }

                        // Companion superpower toggles (includes Pixel Restricted Settings shortcut)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (accessibilityConnected) {
                                Button(onClick = { openAccessibilitySettings() }) { Text("Hotkeys & Touch: On") }
                            } else {
                                OutlinedButton(onClick = { openAccessibilitySettings() }) { Text("Enable Hotkeys & Touch") }
                                OutlinedButton(onClick = { openAppDetailsForRestrictedSettings() }) { Text("Allow Restricted Settings") }
                            }
                            if (dockRunning) {
                                Button(onClick = { stopQuickDock() }) { Text("Edge Dock: On") }
                            } else {
                                OutlinedButton(onClick = { startQuickDock() }) { Text("Start Edge Dock") }
                            }
                        }

                        // Quick launch strip for Paulino Desktop on the monitor
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                enabled = desktopInstalled,
                                onClick = { triggerDesktop(GlobalDesktopAction.COMMAND_PALETTE) }
                            ) { Text("Commands") }
                            OutlinedButton(
                                enabled = desktopInstalled,
                                onClick = { triggerDesktop(GlobalDesktopAction.FILES_WINDOW) }
                            ) { Text("Files") }
                            OutlinedButton(
                                enabled = desktopInstalled,
                                onClick = { triggerDesktop(GlobalDesktopAction.NOTES_WINDOW) }
                            ) { Text("Notes") }
                            OutlinedButton(
                                enabled = desktopInstalled,
                                onClick = { triggerDesktop(GlobalDesktopAction.SHOW_DESKTOP) }
                            ) { Text("Desktop") }
                            OutlinedButton(onClick = { adjustVolume(AudioManager.ADJUST_LOWER) }) { Text("Vol -") }
                            OutlinedButton(onClick = { adjustVolume(AudioManager.ADJUST_RAISE) }) { Text("Vol +") }
                        }

                        // Multi-touch trackpad surface
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .clip(RoundedCornerShape(18.dp))
                                .background(Color(0xFF202028))
                                .border(1.dp, Color(0xFF3A3A48), RoundedCornerShape(18.dp))
                                .pointerInput(monitorId, monitorWidth, monitorHeight, sensitivity) {
                                    awaitEachGesture {
                                        val firstDown = awaitFirstDown(requireUnconsumed = false)
                                        val downTime = System.currentTimeMillis()
                                        var totalDist = 0f
                                        var maxPointers = 1
                                        var lastX = firstDown.position.x
                                        var lastY = firstDown.position.y
                                        var twoFingerDeltaY = 0f

                                        while (true) {
                                            val event = awaitPointerEvent()
                                            val active = event.changes.filter { it.pressed }
                                            if (active.size > maxPointers) maxPointers = active.size
                                            if (active.isEmpty()) break

                                            val primary = active.first()
                                            val dx = primary.position.x - lastX
                                            val dy = primary.position.y - lastY
                                            lastX = primary.position.x
                                            lastY = primary.position.y
                                            totalDist += hypot(dx.toDouble(), dy.toDouble()).toFloat()

                                            if (active.size >= 2) {
                                                twoFingerDeltaY += dy
                                            } else if (dx != 0f || dy != 0f) {
                                                pointer = TouchpadEngine.applyDelta(
                                                    current = pointer,
                                                    dx = dx,
                                                    dy = dy,
                                                    sensitivity = sensitivity,
                                                    displayWidth = monitorWidth,
                                                    displayHeight = monitorHeight
                                                )
                                                QuickDockService.instance?.updateCursor(pointer.x.toInt(), pointer.y.toInt())
                                            }
                                            event.changes.forEach { it.consume() }
                                        }

                                        val elapsed = System.currentTimeMillis() - downTime
                                        if (TouchpadEngine.isTap(totalDist, elapsed)) {
                                            if (maxPointers >= 2) injectRightClick() else injectLeftClick()
                                        } else if (maxPointers >= 2 && abs(twoFingerDeltaY) > 12f) {
                                            injectScroll(twoFingerDeltaY)
                                        }
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    "Touchpad Surface",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color(0xFFD0D0DC)
                                )
                                Text(
                                    "1-finger move & tap · 2-finger scroll & right-click",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF9090A4)
                                )
                                Text(
                                    "Cursor: (${pointer.x.toInt()}, ${pointer.y.toInt()})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFE95420),
                                    modifier = Modifier.padding(top = 6.dp)
                                )
                            }
                        }

                        // Physical-style mouse buttons + Back
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(onClick = { injectLeftClick() }, modifier = Modifier.weight(1f)) { Text("Left click") }
                            OutlinedButton(onClick = { injectRightClick() }, modifier = Modifier.weight(1f)) { Text("Right click") }
                            OutlinedButton(onClick = { GlobalShortcutService.instance?.performBack() }) { Text("Back") }
                        }

                        // Sensitivity slider
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Speed", style = MaterialTheme.typography.labelMedium)
                            Slider(
                                value = sensitivity,
                                onValueChange = { sensitivity = TouchpadEngine.clampSensitivity(it) },
                                valueRange = TouchpadEngine.MIN_SENSITIVITY..TouchpadEngine.MAX_SENSITIVITY,
                                modifier = Modifier.weight(1f)
                            )
                            Text(String.format("%.1fx", sensitivity), style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        displayManager?.registerDisplayListener(displayListener, mainHandler)
        refreshConnectionState()
    }

    override fun onStop() {
        displayManager?.unregisterDisplayListener(displayListener)
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        refreshConnectionState()
    }

    @Suppress("DEPRECATION")
    private fun currentActivityDisplayId(): Int =
        if (Build.VERSION.SDK_INT >= 30) display?.displayId ?: Display.DEFAULT_DISPLAY
        else windowManager.defaultDisplay.displayId

    private fun refreshConnectionState() {
        desktopInstalled = DesktopBridge.isDesktopInstalled(this)
        accessibilityConnected = GlobalShortcutService.isConnected
        dockRunning = QuickDockService.isRunning
        onExternalDisplay = currentActivityDisplayId() != Display.DEFAULT_DISPLAY
        diagnosticError = QuickDockService.lastError ?: GlobalShortcutService.lastGestureError

        val preferred = intent?.getIntExtra(
            "com.paulinotech.paulinocompanion.EXTRA_TARGET_DISPLAY_ID",
            Display.DEFAULT_DISPLAY
        ) ?: Display.DEFAULT_DISPLAY
        val monitor = DesktopBridge.connectedMonitor(this)
        if (monitor != null) {
            val changed = monitorId != monitor.displayId
            monitorId = monitor.displayId
            val (w, h) = DesktopBridge.displaySize(this, monitor)
            monitorWidth = w
            monitorHeight = h
            if (changed) pointer = TouchpadEngine.centerOf(w, h)
        } else {
            monitorId = preferred
        }
        statusText = when {
            !desktopInstalled -> "Install Paulino Desktop"
            !accessibilityConnected -> "Enable Hotkeys & Touch (Allow Restricted Settings first on Pixel)"
            else -> "Connected"
        }
    }

    private fun moveTouchpadToPhone() {
        val relaunch = Intent(this, TouchpadActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
        val options = ActivityOptions.makeBasic().setLaunchDisplayId(Display.DEFAULT_DISPLAY)
        try {
            startActivity(relaunch, options.toBundle())
        } catch (error: RuntimeException) {
            diagnosticError = "Could not move to phone screen: ${error.message ?: error.javaClass.simpleName}"
        }
    }

    private fun triggerDesktop(action: GlobalDesktopAction) {
        val ok = DesktopBridge.dispatch(this, action, monitorId)
        statusText = if (ok) "Sent ${action.label}" else "Could not reach Paulino Desktop"
    }

    private fun injectLeftClick() {
        val service = GlobalShortcutService.instance
        if (service == null) {
            statusText = "Enable Hotkeys & Touch service first"
            return
        }
        service.performTap(monitorId, pointer.x, pointer.y)
        diagnosticError = GlobalShortcutService.lastGestureError
    }

    private fun injectRightClick() {
        val service = GlobalShortcutService.instance
        if (service == null) {
            statusText = "Enable Hotkeys & Touch service first"
            return
        }
        service.performLongPress(monitorId, pointer.x, pointer.y)
        diagnosticError = GlobalShortcutService.lastGestureError
    }

    private fun injectScroll(deltaY: Float) {
        val service = GlobalShortcutService.instance ?: return
        val vector = TouchpadEngine.scrollGesture(pointer, deltaY, monitorWidth, monitorHeight)
        service.performScroll(monitorId, vector)
        diagnosticError = GlobalShortcutService.lastGestureError
    }

    private fun adjustVolume(direction: Int) {
        val audio = getSystemService(AudioManager::class.java) ?: return
        audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, AudioManager.FLAG_SHOW_UI)
    }

    private fun openAccessibilitySettings() {
        try {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        } catch (_: RuntimeException) {
            statusText = "Open Accessibility settings manually"
        }
    }

    private fun openAppDetailsForRestrictedSettings() {
        try {
            startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))
            )
        } catch (_: RuntimeException) {
            statusText = "Open Settings > Apps > Paulino Companion > ⋮ > Allow restricted settings"
        }
    }

    private fun startQuickDock() {
        if (!Settings.canDrawOverlays(this)) {
            val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))
            try {
                startActivity(intent)
            } catch (_: RuntimeException) {
                statusText = "Grant overlay permission in Settings"
            }
            return
        }
        startService(Intent(this, QuickDockService::class.java).setAction(QuickDockService.ACTION_START))
        mainHandler.postDelayed({
            dockRunning = QuickDockService.isRunning
            diagnosticError = QuickDockService.lastError
            statusText = if (dockRunning) "Edge dock active" else "Edge dock did not start"
        }, 350L)
    }

    private fun stopQuickDock() {
        startService(Intent(this, QuickDockService::class.java).setAction(QuickDockService.ACTION_STOP))
        dockRunning = false
        diagnosticError = null
        statusText = "Edge dock stopped"
    }
}
