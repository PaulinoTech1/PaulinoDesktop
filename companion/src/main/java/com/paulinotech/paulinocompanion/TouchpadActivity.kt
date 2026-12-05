package com.paulinotech.paulinocompanion

import android.content.Intent
import android.graphics.Point
import android.media.AudioManager
import android.net.Uri
import android.os.Bundle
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
import kotlin.math.hypot

/**
 * Display-0 Phone Touchpad & Quick-Launch Deck for Paulino Desktop.
 * Turns the phone screen into a multi-touch trackpad, left/right mouse buttons, media controller,
 * and quick launcher while Paulino Desktop runs on an external monitor.
 */
class TouchpadActivity : ComponentActivity() {
    private var monitorId by mutableIntStateOf(Display.DEFAULT_DISPLAY)
    private var monitorWidth by mutableIntStateOf(1920)
    private var monitorHeight by mutableIntStateOf(1080)
    private var pointer by mutableStateOf(TouchpadEngine.centerOf(1920, 1080))
    private var sensitivity by mutableFloatStateOf(TouchpadEngine.DEFAULT_SENSITIVITY)
    private var statusText by mutableStateOf("Ready")
    private var accessibilityConnected by mutableStateOf(false)
    private var dockRunning by mutableStateOf(false)
    private var desktopInstalled by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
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

                        // Companion superpower toggles
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (accessibilityConnected) {
                                Button(onClick = { openAccessibilitySettings() }) { Text("Hotkeys & Touch: On") }
                            } else {
                                OutlinedButton(onClick = { openAccessibilitySettings() }) { Text("Enable Hotkeys & Touch") }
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
                                        } else if (maxPointers >= 2 && kotlin.math.abs(twoFingerDeltaY) > 12f) {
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

    override fun onResume() {
        super.onResume()
        refreshConnectionState()
    }

    @Suppress("DEPRECATION")
    private fun refreshConnectionState() {
        desktopInstalled = DesktopBridge.isDesktopInstalled(this)
        accessibilityConnected = GlobalShortcutService.isConnected
        dockRunning = QuickDockService.isRunning

        val preferred = intent?.getIntExtra(
            "com.paulinotech.paulinocompanion.EXTRA_TARGET_DISPLAY_ID",
            Display.DEFAULT_DISPLAY
        ) ?: Display.DEFAULT_DISPLAY
        val monitor = DesktopBridge.connectedMonitor(this)
        if (monitor != null) {
            monitorId = monitor.displayId
            val size = Point()
            monitor.getRealSize(size)
            if (size.x > 0 && size.y > 0) {
                monitorWidth = size.x
                monitorHeight = size.y
                pointer = TouchpadEngine.centerOf(monitorWidth, monitorHeight)
            }
        } else {
            monitorId = preferred
        }
        statusText = when {
            !desktopInstalled -> "Install Paulino Desktop"
            !accessibilityConnected -> "Enable Hotkeys & Touch to click"
            else -> "Connected"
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
    }

    private fun injectRightClick() {
        val service = GlobalShortcutService.instance
        if (service == null) {
            statusText = "Enable Hotkeys & Touch service first"
            return
        }
        service.performLongPress(monitorId, pointer.x, pointer.y)
    }

    private fun injectScroll(deltaY: Float) {
        val service = GlobalShortcutService.instance ?: return
        val vector = TouchpadEngine.scrollGesture(pointer, deltaY, monitorWidth, monitorHeight)
        service.performScroll(monitorId, vector)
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
        dockRunning = true
        statusText = "Edge dock started"
    }

    private fun stopQuickDock() {
        startService(Intent(this, QuickDockService::class.java).setAction(QuickDockService.ACTION_STOP))
        dockRunning = false
        statusText = "Edge dock stopped"
    }
}
