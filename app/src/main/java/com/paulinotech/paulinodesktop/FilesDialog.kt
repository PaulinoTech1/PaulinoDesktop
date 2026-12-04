package com.paulinotech.paulinodesktop

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

@Composable
internal fun FilesDialog(
    folderName: String?,
    crumbs: List<FolderCrumb>,
    entries: List<FolderEntry>,
    truncated: Boolean,
    loading: Boolean,
    onChooseFolder: () -> Unit,
    onNavigateCrumb: (Int) -> Unit,
    onGoUp: () -> Unit,
    onOpenEntry: (FolderEntry) -> Unit,
    onShareFile: (FolderEntry) -> Unit,
    onOpenInSystem: () -> Unit,
    onCreateFolder: (String) -> Unit,
    onRefresh: () -> Unit,
    onClose: () -> Unit
) {
    var query by remember(crumbs) { mutableStateOf("") }
    var sort by remember { mutableStateOf(FileSort.NAME) }
    var newFolderOpen by remember { mutableStateOf(false) }
    var newFolderName by remember { mutableStateOf("") }
    val shown = remember(entries, query, sort) { FileFormatting.filter(entries, query, sort) }

    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.94f).fillMaxHeight(0.88f).widthIn(max = 920.dp).desktopPointer(),
            shape = MaterialTheme.shapes.medium,
            tonalElevation = 8.dp
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Files", style = MaterialTheme.typography.titleLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (folderName != null) {
                            OutlinedButton(onClick = onRefresh) { Text("Refresh", maxLines = 1, softWrap = false) }
                        }
                        OutlinedButton(onClick = onClose) { Text("Close", maxLines = 1, softWrap = false) }
                    }
                }

                if (folderName == null) {
                    Column(
                        modifier = Modifier.weight(1f).fillMaxWidth().padding(vertical = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("No folder connected yet.", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Choose a folder on this phone (such as Documents or Downloads) to browse subfolders, open files, share them, and save notes here.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Button(onClick = onChooseFolder) { Text("Choose a folder") }
                    }
                } else {
                    // Breadcrumb navigation bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (crumbs.size > 1) {
                            OutlinedButton(onClick = onGoUp) { Text("↑ Up", maxLines = 1, softWrap = false) }
                        }
                        LazyRow(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            itemsIndexed(crumbs) { index, crumb ->
                                val last = index == crumbs.lastIndex
                                Text(
                                    text = if (index == 0) crumb.name else "/ ${crumb.name}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = if (last) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (last) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .pointerHoverIcon(PointerIcon.Hand)
                                        .clickable(enabled = !last) { onNavigateCrumb(index) }
                                        .padding(horizontal = 6.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { newFolderOpen = !newFolderOpen }) {
                            Text(if (newFolderOpen) "Cancel folder" else "New folder", maxLines = 1, softWrap = false)
                        }
                        OutlinedButton(onClick = onOpenInSystem) { Text("System Files", maxLines = 1, softWrap = false) }
                        OutlinedButton(onClick = onChooseFolder) { Text("Change folder", maxLines = 1, softWrap = false) }
                    }

                    if (newFolderOpen) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = newFolderName,
                                onValueChange = { newFolderName = it },
                                label = { Text("Folder name") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    val clean = newFolderName.trim()
                                    if (clean.isNotEmpty()) {
                                        onCreateFolder(clean)
                                        newFolderName = ""
                                        newFolderOpen = false
                                    }
                                },
                                enabled = newFolderName.isNotBlank()
                            ) { Text("Create") }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            placeholder = { Text("Filter this folder") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        FileSort.entries.forEach { option ->
                            if (option == sort) {
                                Button(onClick = { sort = option }) { Text(option.label, maxLines = 1, softWrap = false) }
                            } else {
                                OutlinedButton(onClick = { sort = option }) { Text(option.label, maxLines = 1, softWrap = false) }
                            }
                        }
                    }

                    if (loading) {
                        Text("Loading folder…", style = MaterialTheme.typography.bodyMedium)
                    } else if (shown.isEmpty()) {
                        Text(
                            if (query.isBlank()) "This folder is empty." else "No files match \"$query\".",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }

                    LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        itemsIndexed(shown, key = { _, item -> item.uri }) { _, entry ->
                            FileBrowserRow(
                                entry = entry,
                                onOpen = { onOpenEntry(entry) },
                                onShare = { onShareFile(entry) }
                            )
                        }
                    }

                    if (truncated) {
                        Text(
                            "Showing the first ${entries.size} items to keep memory low. Open System Files to see more.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FileBrowserRow(
    entry: FolderEntry,
    onOpen: () -> Unit,
    onShare: () -> Unit
) {
    val interaction = remember(entry.uri) { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val badge = remember(entry.name, entry.folder, entry.mimeType) { FileFormatting.badge(entry) }
    val sizeText = remember(entry.sizeBytes, entry.folder) { if (entry.folder) "Folder" else FileFormatting.size(entry.sizeBytes) ?: "File" }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = if (hovered) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .pointerHoverIcon(PointerIcon.Hand)
                .clickable(interactionSource = interaction, indication = null, onClick = onOpen)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (entry.folder) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    badge,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (entry.folder) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    if (entry.folder) "${entry.name}/" else entry.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (entry.folder) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    sizeText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (!entry.folder) {
                TextButton(onClick = onShare) { Text("Share") }
            }
        }
    }
}
