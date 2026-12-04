package com.paulinotech.paulinodesktop

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
internal fun ClipboardDialog(
    recentClips: List<String>,
    pinnedSnippets: List<String>,
    onCopy: (String) -> Unit,
    onPin: (String) -> Unit,
    onUnpin: (String) -> Unit,
    onClearRecent: () -> Unit,
    onClose: () -> Unit
) {
    var draft by remember { mutableStateOf("") }
    val pinnedSet = remember(pinnedSnippets) { pinnedSnippets.toSet() }

    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.94f).fillMaxHeight(0.84f).widthIn(max = 820.dp).desktopPointer(),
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
                        Text("Clipboard & Snippets", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Pin text you paste often (email, address, links) · Ctrl+Shift+V",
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
                        value = draft,
                        onValueChange = { draft = it.take(PinnedSnippetsPolicy.MAX_CHARS) },
                        label = { Text("Add a pinned snippet") },
                        placeholder = { Text("e.g. your email, phone, or signature") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            val clean = draft.trim()
                            if (clean.isNotEmpty()) {
                                onPin(clean)
                                draft = ""
                            }
                        },
                        enabled = draft.isNotBlank() && pinnedSnippets.size < PinnedSnippetsPolicy.LIMIT
                    ) { Text("Pin") }
                }

                LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    item(key = "hdr-pinned") {
                        Text(
                            "Pinned (${pinnedSnippets.size}/${PinnedSnippetsPolicy.LIMIT})",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                    if (pinnedSnippets.isEmpty()) {
                        item(key = "empty-pinned") {
                            Text(
                                "No pinned snippets yet. Add one above or pin any recent clip below.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        items(pinnedSnippets, key = { "pin:$it" }) { snippet ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    snippet,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedButton(onClick = { onCopy(snippet); onClose() }) { Text("Copy") }
                                TextButton(onClick = { onUnpin(snippet) }) { Text("Unpin") }
                            }
                        }
                    }

                    item(key = "hdr-recent") {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Recent this session (${recentClips.size})", style = MaterialTheme.typography.titleMedium)
                            if (recentClips.isNotEmpty()) {
                                TextButton(onClick = onClearRecent) { Text("Clear recent") }
                            }
                        }
                    }
                    if (recentClips.isEmpty()) {
                        item(key = "empty-recent") {
                            Text(
                                "Text you copy while Paulino Desktop is open appears here.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        items(recentClips, key = { "clip:$it" }) { clip ->
                            val alreadyPinned = clip in pinnedSet
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    clip,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedButton(onClick = { onCopy(clip); onClose() }) { Text("Copy") }
                                if (!alreadyPinned && pinnedSnippets.size < PinnedSnippetsPolicy.LIMIT) {
                                    TextButton(onClick = { onPin(clip) }) { Text("Pin") }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
