package com.paulinotech.paulinodesktop

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/** Offline laptop cheat sheet & shortcut reference (F1 or Ctrl+/). */
@Composable
internal fun HelpDialog(onOpenSetupGuide: () -> Unit, onClose: () -> Unit) {
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.94f).fillMaxHeight(0.86f).widthIn(max = 840.dp).desktopPointer(),
            shape = MaterialTheme.shapes.medium,
            tonalElevation = 8.dp
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Help & shortcuts", style = MaterialTheme.typography.titleLarge)
                        Text("Works completely offline · Press F1 or Ctrl+/ anytime", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { onClose(); onOpenSetupGuide() }) { Text("Setup guide") }
                        OutlinedButton(onClick = onClose) { Text("Close") }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Keyboard shortcuts", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    ShellMode.keyboardShortcutLines().forEach { (key, desc) ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(key, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, modifier = Modifier.widthIn(min = 160.dp))
                            Text(desc, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        }
                    }

                    Text("Command Palette tricks (Ctrl+Space)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("• Math calculator: type 25 x 14, (120 + 45) / 3, 15% of 80, or 2^10 → Enter copies the answer.", style = MaterialTheme.typography.bodyMedium)
                    Text("• Unit converter: type 10 km to mi, 72 f to c, 5 ft to cm, 1 kg to lb, or 1024 mb to gb → Enter copies.", style = MaterialTheme.typography.bodyMedium)
                    Text("• Files & Web apps: type any filename in your connected folder or any pinned web app name to open it directly.", style = MaterialTheme.typography.bodyMedium)

                    Text("USB to a computer", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    UsbConfig.helpLines().forEach { line ->
                        Text("• $line", style = MaterialTheme.typography.bodyMedium)
                    }

                    Text("Files, Notes & PDFs", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("• Pin up to 4 folders (Documents, Downloads, School) in the Files browser (Ctrl+E), preview PDFs/images/text built-in, rename, delete, or share.", style = MaterialTheme.typography.bodyMedium)
                    Text("• Open any .txt or .md file directly in Notes (Ctrl+N) to edit and save back, or export/print any note to a real PDF.", style = MaterialTheme.typography.bodyMedium)

                    Text("Switching apps on a phone or mirrored TV", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("• Turn on Session Notification in Settings so Commands, Files, and Notes stay 1 tap away in the notification shade while using Chrome or Docs.", style = MaterialTheme.typography.bodyMedium)
                    Text("• On a Desktop Mode monitor, right-click any app (or press Shift+F10) to Snap left half, Snap right half, open in a window, or open full screen.", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}
