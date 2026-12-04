package com.paulinotech.paulinodesktop

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

@Composable
internal fun WebShortcutsDialog(
    shortcuts: List<WebShortcut>,
    onAdd: (title: String, url: String) -> Unit,
    onAddPreset: (WebShortcut) -> Unit,
    onOpen: (WebShortcut) -> Unit,
    onDelete: (String) -> Unit,
    onClose: () -> Unit
) {
    var titleDraft by remember { mutableStateOf("") }
    var urlDraft by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }
    val existingUrls = remember(shortcuts) { shortcuts.map { it.url.lowercase() }.toSet() }
    val availablePresets = remember(existingUrls) {
        WebShortcutPolicy.starterPresets.filterNot { it.url.lowercase() in existingUrls }
    }

    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.94f).fillMaxHeight(0.86f).widthIn(max = 820.dp).desktopPointer(),
            shape = MaterialTheme.shapes.medium,
            tonalElevation = 8.dp
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Web apps", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Pin websites to your desktop and Command Palette to save phone storage.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(onClick = onClose) { Text("Close") }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = titleDraft,
                        onValueChange = { titleDraft = it },
                        label = { Text("Name (optional)") },
                        singleLine = true,
                        modifier = Modifier.weight(0.4f)
                    )
                    OutlinedTextField(
                        value = urlDraft,
                        onValueChange = { urlDraft = it; errorText = null },
                        label = { Text("Website address") },
                        placeholder = { Text("docs.google.com") },
                        singleLine = true,
                        modifier = Modifier.weight(0.6f)
                    )
                    Button(
                        onClick = {
                            val normalized = WebShortcutPolicy.normalizeUrl(urlDraft)
                            if (normalized == null) {
                                errorText = "Enter a valid web address like docs.google.com"
                            } else {
                                val title = titleDraft.trim().ifEmpty { WebShortcutPolicy.defaultTitle(normalized) }
                                onAdd(title, normalized)
                                titleDraft = ""
                                urlDraft = ""
                                errorText = null
                            }
                        },
                        enabled = urlDraft.isNotBlank() && shortcuts.size < WebShortcutPolicy.LIMIT
                    ) { Text("Pin") }
                }

                errorText?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }

                if (availablePresets.isNotEmpty() && shortcuts.size < WebShortcutPolicy.LIMIT) {
                    Text("Quick presets", style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        availablePresets.forEach { preset ->
                            OutlinedButton(onClick = { onAddPreset(preset) }) {
                                Text("+ ${preset.title}", maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }

                Text("Pinned (${shortcuts.size}/${WebShortcutPolicy.LIMIT})", style = MaterialTheme.typography.titleMedium)
                if (shortcuts.isEmpty()) {
                    Text(
                        "No web apps pinned yet. Pick a quick preset above or add any website.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        items(shortcuts, key = { it.id }) { item ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        WebShortcutPolicy.hostLabel(item.url),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                OutlinedButton(onClick = { onOpen(item) }) { Text("Open") }
                                TextButton(onClick = { onDelete(item.id) }) { Text("Remove") }
                            }
                        }
                    }
                }
            }
        }
    }
}
