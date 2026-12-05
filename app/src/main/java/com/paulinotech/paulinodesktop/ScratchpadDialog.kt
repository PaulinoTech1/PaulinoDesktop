package com.paulinotech.paulinodesktop

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

@Composable
internal fun ScratchpadDialog(
    notes: List<ScratchNote>,
    selectedId: String?,
    hasFolder: Boolean,
    folderName: String?,
    linkedFileName: String? = null,
    linkedFileBody: String? = null,
    onSaveLinkedFile: (String) -> Unit = {},
    onCloseLinkedFile: () -> Unit = {},
    onSelect: (String) -> Unit,
    onCreate: () -> Unit,
    onSave: (id: String, title: String, body: String) -> Unit,
    onDelete: (String) -> Unit,
    onCopy: (String) -> Unit,
    onShare: (title: String, body: String) -> Unit,
    onExportToFolder: (title: String, body: String) -> Unit,
    onExportPdfToFolder: (title: String, body: String) -> Unit = { _, _ -> },
    onPrintPdf: (title: String, body: String) -> Unit = { _, _ -> },
    onClose: () -> Unit
) {
    val editingFile = linkedFileName != null
    val active = notes.firstOrNull { it.id == selectedId } ?: notes.firstOrNull() ?: ScratchpadPolicy.defaultNote
    var titleDraft by remember(active.id, linkedFileName) { mutableStateOf(linkedFileName ?: active.title) }
    var bodyDraft by remember(active.id, linkedFileName) { mutableStateOf(if (editingFile) linkedFileBody.orEmpty() else active.body) }

    LaunchedEffect(active.id, active.title, linkedFileName) {
        if (!editingFile && titleDraft != active.title && active.title.isNotEmpty() && titleDraft.isEmpty()) {
            titleDraft = active.title
        }
    }

    fun persistCurrent() {
        if (editingFile) return
        val cleanTitle = titleDraft.trim().ifEmpty { "Untitled" }
        if (cleanTitle != active.title || bodyDraft != active.body) {
            onSave(active.id, cleanTitle, bodyDraft)
        }
    }

    Dialog(
        onDismissRequest = {
            persistCurrent()
            onClose()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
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
                    Column(modifier = Modifier.weight(1f)) {
                        Text(if (editingFile) "Edit file" else "Notes", style = MaterialTheme.typography.titleLarge)
                        Text(
                            (if (editingFile) "Editing $linkedFileName · " else "Offline scratchpad · ") + ScratchpadPolicy.statsLabel(bodyDraft),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (!editingFile) {
                            OutlinedButton(
                                onClick = {
                                    persistCurrent()
                                    onCreate()
                                },
                                enabled = notes.size < ScratchpadPolicy.LIMIT
                            ) { Text("New note", maxLines = 1, softWrap = false) }
                        }
                        OutlinedButton(onClick = {
                            persistCurrent()
                            onClose()
                        }) { Text("Close", maxLines = 1, softWrap = false) }
                    }
                }

                if (editingFile) {
                    Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "File: $linkedFileName",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { onSaveLinkedFile(bodyDraft) }) { Text("Save file") }
                                TextButton(onClick = onCloseLinkedFile) { Text("Back to notes") }
                            }
                        }
                    }
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(notes, key = { it.id }) { note ->
                            val label = note.title.ifBlank { "Untitled" }
                            if (note.id == active.id) {
                                Button(onClick = { onSelect(note.id) }) {
                                    Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            } else {
                                OutlinedButton(onClick = {
                                    persistCurrent()
                                    onSelect(note.id)
                                }) {
                                    Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = titleDraft,
                        onValueChange = {
                            titleDraft = it
                            onSave(active.id, it.trim().ifEmpty { "Untitled" }, bodyDraft)
                        },
                        label = { Text("Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                OutlinedTextField(
                    value = bodyDraft,
                    onValueChange = { next ->
                        val bounded = next.take(ScratchpadPolicy.MAX_BODY_CHARS)
                        bodyDraft = bounded
                        if (!editingFile) {
                            onSave(active.id, titleDraft.trim().ifEmpty { "Untitled" }, bounded)
                        }
                    },
                    placeholder = { Text("Write notes, essays, resumes, messages, or to-do lists…") },
                    modifier = Modifier.fillMaxWidth().weight(1f)
                )

                val docTitle = titleDraft.trim().ifEmpty { "Note" }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (editingFile) {
                        Button(onClick = { onSaveLinkedFile(bodyDraft) }) { Text("Save file", maxLines = 1, softWrap = false) }
                    } else {
                        Button(
                            onClick = { onCopy(bodyDraft) },
                            enabled = bodyDraft.isNotBlank()
                        ) { Text("Copy text", maxLines = 1, softWrap = false) }
                    }
                    OutlinedButton(
                        onClick = { onPrintPdf(docTitle, bodyDraft) },
                        enabled = bodyDraft.isNotBlank()
                    ) { Text("Print / PDF", maxLines = 1, softWrap = false) }
                    if (hasFolder) {
                        OutlinedButton(
                            onClick = { onExportPdfToFolder(docTitle, bodyDraft) },
                            enabled = bodyDraft.isNotBlank()
                        ) { Text("Save .pdf to ${folderName ?: "folder"}", maxLines = 1, softWrap = false) }
                        if (!editingFile) {
                            OutlinedButton(
                                onClick = { onExportToFolder(docTitle, bodyDraft) },
                                enabled = bodyDraft.isNotBlank()
                            ) { Text("Save .txt", maxLines = 1, softWrap = false) }
                        }
                    }
                    OutlinedButton(
                        onClick = { onShare(docTitle, bodyDraft) },
                        enabled = bodyDraft.isNotBlank()
                    ) { Text("Share", maxLines = 1, softWrap = false) }
                    if (!editingFile && notes.size > 1) {
                        OutlinedButton(onClick = { onDelete(active.id) }) {
                            Text("Delete note", maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }
    }
}
