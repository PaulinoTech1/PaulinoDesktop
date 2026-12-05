package com.paulinotech.paulinodesktop

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog

@Composable
internal fun SettingsDialog(
    themeMode: ThemeMode,
    onThemeChange: (ThemeMode) -> Unit,
    wallpaper: DesktopWallpaper,
    onWallpaperChange: (DesktopWallpaper) -> Unit,
    sessionOn: Boolean,
    onSessionChange: (Boolean) -> Unit,
    sessionHint: String?,
    onNotificationSettings: () -> Unit,
    nanoEnabled: Boolean,
    onNanoChange: (Boolean) -> Unit,
    screenMirroring: Boolean,
    onScreenMirroringChange: (Boolean) -> Unit,
    hardware: HardwareSnapshot?,
    tierChoice: TierChoice,
    onTierChoice: (TierChoice) -> Unit,
    nanoNotRecommended: Boolean,
    onRefreshHardware: () -> Unit,
    folderName: String?,
    usbHeadline: String,
    usbDetail: String,
    usbPinSaved: Boolean = false,
    onClearUsbPin: () -> Unit = {},
    secondaryHomeEnabled: Boolean = false,
    onSecondaryHomeChange: (Boolean) -> Unit = {},
    companionInstalled: Boolean = false,
    onOpenTouchpad: () -> Unit = {},
    onChooseFolder: () -> Unit,
    onForgetFolder: () -> Unit,
    onNotificationAccess: () -> Unit,
    onTryNano: () -> Unit,
    onOpenSetupGuide: () -> Unit = {},
    onClose: () -> Unit
) {
    Dialog(onDismissRequest = onClose) {
        Surface(modifier = Modifier.desktopPointer(), shape = MaterialTheme.shapes.medium, tonalElevation = 8.dp) {
            Column(
                modifier = Modifier.heightIn(max = 560.dp).padding(20.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Settings", style = MaterialTheme.typography.titleLarge)
                OutlinedButton(onClick = onOpenSetupGuide, modifier = Modifier.fillMaxWidth()) { Text("Laptop setup guide") }
                Text("Appearance", style = MaterialTheme.typography.titleMedium)
                Text("Theme", style = MaterialTheme.typography.titleMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        val label = mode.name.lowercase().replaceFirstChar(Char::uppercase)
                        if (mode == themeMode) Button(onClick = { onThemeChange(mode) }) { Text(label, maxLines = 1, softWrap = false) }
                        else OutlinedButton(onClick = { onThemeChange(mode) }) { Text(label, maxLines = 1, softWrap = false) }
                    }
                }
                Text("Wallpaper", style = MaterialTheme.typography.titleMedium)
                Text("Shown only behind Paulino Desktop. Your phone's own wallpaper does not change.", style = MaterialTheme.typography.bodyMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DesktopWallpaper.entries.forEach { choice ->
                        if (choice == wallpaper) Button(onClick = { onWallpaperChange(choice) }) { Text(choice.label, maxLines = 1, softWrap = false) }
                        else OutlinedButton(onClick = { onWallpaperChange(choice) }) { Text(choice.label, maxLines = 1, softWrap = false) }
                    }
                }
                Text("External display home", style = MaterialTheme.typography.titleMedium)
                Text(SecondaryHomePolicy.SETTINGS_BLURB, style = MaterialTheme.typography.bodyMedium)
                if (secondaryHomeEnabled) Button(onClick = { onSecondaryHomeChange(false) }, modifier = Modifier.fillMaxWidth()) {
                    Text(SecondaryHomePolicy.statusLabel(true))
                } else OutlinedButton(onClick = { onSecondaryHomeChange(true) }, modifier = Modifier.fillMaxWidth()) {
                    Text(SecondaryHomePolicy.statusLabel(false))
                }
                Text("Paulino Companion", style = MaterialTheme.typography.titleMedium)
                Text(
                    if (companionInstalled) {
                        "Paulino Companion is installed. The phone screen can be a trackpad for the monitor, with optional global hotkeys and an edge dock."
                    } else {
                        "Install the optional Paulino Companion app for Phone Touchpad mode, global Ctrl+Space and Alt+Tab, and a quick edge dock."
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
                if (companionInstalled) {
                    Button(onClick = onOpenTouchpad, modifier = Modifier.fillMaxWidth()) { Text("Open Phone Touchpad on the phone screen") }
                }
                Text("Session", style = MaterialTheme.typography.titleMedium)
                Text("A notification keeps Commands and the three workspace keys available while another window is focused.", style = MaterialTheme.typography.bodyMedium)
                if (sessionOn) Button(onClick = { onSessionChange(false) }, modifier = Modifier.fillMaxWidth()) { Text("Session notification on") }
                else OutlinedButton(onClick = { onSessionChange(true) }, modifier = Modifier.fillMaxWidth()) { Text("Turn on session notification") }
                if (sessionHint != null) {
                    Text(sessionHint, style = MaterialTheme.typography.bodyMedium)
                    OutlinedButton(onClick = onNotificationSettings, modifier = Modifier.fillMaxWidth()) { Text("Open notification settings") }
                }
                Text("Keyboard", style = MaterialTheme.typography.titleMedium)
                Text("These shortcuts work while Paulino Desktop is focused. To use Commands or a workspace from another app, turn on the session notification.", style = MaterialTheme.typography.bodyMedium)
                ShellMode.keyboardShortcutLines().forEach { (key, action) ->
                    Text("$key  ·  $action", style = MaterialTheme.typography.bodyMedium)
                }
                Text("Screen mirroring", style = MaterialTheme.typography.titleMedium)
                Text(ScreenMirror.SETTINGS_BLURB, style = MaterialTheme.typography.bodyMedium)
                if (screenMirroring) Button(onClick = { onScreenMirroringChange(false) }, modifier = Modifier.fillMaxWidth()) { Text("Screen mirroring on") }
                else OutlinedButton(onClick = { onScreenMirroringChange(true) }, modifier = Modifier.fillMaxWidth()) { Text("Turn on screen mirroring") }
                Text("USB", style = MaterialTheme.typography.titleMedium)
                Text(usbHeadline, style = MaterialTheme.typography.titleSmall)
                Text(usbDetail, style = MaterialTheme.typography.bodyMedium)
                Text(UsbConfig.summary(), style = MaterialTheme.typography.bodySmall)
                Text(UsbConfig.queryCommand(), style = MaterialTheme.typography.bodySmall)
                if (usbPinSaved) {
                    Text("A computer certificate is saved. A later adb write cannot replace it until you forget it here.", style = MaterialTheme.typography.bodySmall)
                    OutlinedButton(onClick = onClearUsbPin, modifier = Modifier.fillMaxWidth()) { Text("Forget computer certificate") }
                }
                Text("Files", style = MaterialTheme.typography.titleMedium)
                Text(folderName ?: "No folder chosen.", style = MaterialTheme.typography.bodyMedium)
                OutlinedButton(onClick = onChooseFolder, modifier = Modifier.fillMaxWidth()) { Text("Choose a folder") }
                if (folderName != null) OutlinedButton(onClick = onForgetFolder, modifier = Modifier.fillMaxWidth()) { Text("Forget folder") }
                Text("Notifications", style = MaterialTheme.typography.titleMedium)
                Text("Notification access lets the top bar show which apps have posted, plus a redacted title. Message text stays off that bar, and one-time codes in a title are hidden. It stays off until you allow it in system settings.", style = MaterialTheme.typography.bodyMedium)
                OutlinedButton(onClick = onNotificationAccess, modifier = Modifier.fillMaxWidth()) { Text("Notification access") }
                Text("On-device AI (Gemini Nano)", style = MaterialTheme.typography.titleMedium)
                Text("Optional. Uses the phone's on-device Gemini Nano model, which runs on the Tensor TPU, to understand typed sentences and suggest a workspace. It is off until you turn it on. Name search and everything else work without it.", style = MaterialTheme.typography.bodyMedium)
                if (nanoNotRecommended) Text("On-device AI is not recommended on this device. You can still turn it on.", style = MaterialTheme.typography.bodySmall)
                if (nanoEnabled) Button(onClick = { onNanoChange(false) }, modifier = Modifier.fillMaxWidth()) { Text("Gemini Nano on") }
                else OutlinedButton(onClick = { onNanoChange(true) }, modifier = Modifier.fillMaxWidth()) { Text("Turn on Gemini Nano") }
                if (nanoEnabled) OutlinedButton(onClick = onTryNano, modifier = Modifier.fillMaxWidth()) { Text("Try Gemini Nano again") }
                Text("This device", style = MaterialTheme.typography.titleMedium)
                Text("Read from this phone when Settings opens. It stays on the device.", style = MaterialTheme.typography.bodySmall)
                if (hardware == null) Text("Reading…", style = MaterialTheme.typography.bodyMedium)
                else {
                    HardwareFormat.lines(hardware).forEach { (label, value) ->
                        Text("$label: $value", style = MaterialTheme.typography.bodyMedium)
                    }
                    Text(TierPolicy.summary(tierChoice, hardware.specs), style = MaterialTheme.typography.bodyMedium)
                }
                Text("Hardware tier", style = MaterialTheme.typography.titleSmall)
                Text("Tiers come from memory and CPU cores only, never the maker. Every feature works on every tier, and every tier has the same resource budget. The tier is shown for information. It only decides whether Gemini Nano gets a not-recommended note.", style = MaterialTheme.typography.bodySmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TierChoice.entries.forEach { choice ->
                        if (choice == tierChoice) Button(onClick = { onTierChoice(choice) }) { Text(choice.label, maxLines = 1, softWrap = false) }
                        else OutlinedButton(onClick = { onTierChoice(choice) }) { Text(choice.label, maxLines = 1, softWrap = false) }
                    }
                }
                OutlinedButton(onClick = onRefreshHardware, modifier = Modifier.fillMaxWidth()) { Text("Refresh device info") }
                Text("Apps that do not advertise a launcher icon stay hidden.", style = MaterialTheme.typography.bodySmall)
                OutlinedButton(onClick = onClose, modifier = Modifier.fillMaxWidth()) { Text("Close") }
            }
        }
    }
}
