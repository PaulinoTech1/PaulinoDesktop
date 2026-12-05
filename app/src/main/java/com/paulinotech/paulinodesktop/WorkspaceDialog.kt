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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

@Composable
fun WorkspaceDialog(
    profiles: List<WorkspaceProfile>,
    selectedId: String?,
    onSelect: (String) -> Unit,
    apps: List<LaunchableApp>,
    webShortcuts: List<WebShortcut> = emptyList(),
    onCreate: () -> Unit,
    onDuplicate: (WorkspaceProfile) -> Unit,
    onRename: (WorkspaceProfile, String) -> Unit,
    onDelete: (WorkspaceProfile) -> Unit,
    onAdd: (WorkspaceProfile, String) -> Unit,
    onRemove: (WorkspaceProfile, String) -> Unit,
    onMove: (WorkspaceProfile, String, Int) -> Unit,
    onLaunch: (WorkspaceProfile) -> Unit,
    onCreateFromTemplate: (WorkspaceTemplate) -> Unit = {},
    shortcutSlots: List<String?>,
    onAssignShortcut: (Int, String) -> Unit,
    onClose: () -> Unit
) {
    val profile = profiles.firstOrNull { it.id == selectedId } ?: profiles.firstOrNull()
    var appQuery by remember { mutableStateOf("") }
    var nameDraft by remember(profile?.id) { mutableStateOf(profile?.name.orEmpty()) }
    val byKey = apps.associateBy { it.key }
    val webById = webShortcuts.associateBy { it.id }
    val includedKeys = (profile?.appKeys ?: emptyList()).toSet()
    val webCandidates = AppSearch.filter(
        webShortcuts.filterNot { WorkspaceItems.webKey(it.id) in includedKeys },
        appQuery,
        { it.title },
        { WebShortcutPolicy.hostLabel(it.url) }
    )
    val candidates = AppSearch.filter(
        apps.filterNot { it.key in includedKeys },
        appQuery, { it.label }, { it.component.packageName }
    ).take(40)

    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.94f).fillMaxHeight(0.88f).widthIn(max = 900.dp).desktopPointer(),
            shape = MaterialTheme.shapes.medium,
            tonalElevation = 8.dp
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Workspaces", style = MaterialTheme.typography.titleLarge)
                    OutlinedButton(onClick = onClose) { Text("Close") }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(profiles, key = { it.id }) { workspace ->
                        if (workspace.id == profile?.id) Button(onClick = { onSelect(workspace.id) }) { Text(workspace.name) }
                        else OutlinedButton(onClick = { onSelect(workspace.id) }) { Text(workspace.name) }
                    }
                }
                OutlinedButton(onClick = onCreate) { Text("New workspace") }
                Text("Quick laptop templates (auto-fills installed apps)", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    WorkspaceTemplates.all.forEach { template ->
                        OutlinedButton(onClick = { onCreateFromTemplate(template) }) {
                            Text("+ ${template.name}", maxLines = 1, softWrap = false)
                        }
                    }
                }
                if (profile != null) {
                    OutlinedTextField(
                        value = nameDraft,
                        onValueChange = { nameDraft = it },
                        label = { Text("Workspace name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { if (nameDraft.isNotBlank()) onRename(profile, nameDraft.trim()) }) { Text("Save name", maxLines = 1, softWrap = false) }
                        OutlinedButton(onClick = { onDuplicate(profile) }) { Text("Duplicate", maxLines = 1, softWrap = false) }
                        OutlinedButton(onClick = { onDelete(profile) }) { Text("Delete", maxLines = 1, softWrap = false) }
                        Button(onClick = { onLaunch(profile) }) { Text("Launch apps", maxLines = 1, softWrap = false) }
                    }
                    Text("Keyboard shortcut", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        val defaults = listOf("security", "development", "productivity")
                        defaults.indices.forEach { index ->
                            val effective = shortcutSlots.getOrNull(index) ?: defaults[index]
                            val selected = effective == profile.id
                            val label = "Ctrl+${index + 1}"
                            if (selected) Button(onClick = { onAssignShortcut(index + 1, profile.id) }) { Text(label, maxLines = 1, softWrap = false) }
                            else OutlinedButton(onClick = { onAssignShortcut(index + 1, profile.id) }) { Text(label, maxLines = 1, softWrap = false) }
                        }
                    }
                    Text("Apps & Web apps in workspace", style = MaterialTheme.typography.titleMedium)
                    profile.appKeys.forEachIndexed { index, key ->
                        val itemLabel = WorkspaceItems.webId(key)?.let { webId ->
                            webById[webId]?.let { "${it.title} (Web app)" } ?: "Removed web app"
                        } ?: byKey[key]?.label ?: "Unavailable app"
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                itemLabel,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            OutlinedButton(onClick = { onMove(profile, key, -1) }, enabled = index > 0) { Text("↑") }
                            OutlinedButton(onClick = { onMove(profile, key, 1) }, enabled = index < profile.appKeys.lastIndex) { Text("↓") }
                            OutlinedButton(onClick = { onRemove(profile, key) }) { Text("Remove", maxLines = 1, softWrap = false) }
                        }
                    }
                    OutlinedTextField(
                        value = appQuery,
                        onValueChange = { appQuery = it },
                        label = { Text("Find app or web app to add") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyColumn {
                        items(webCandidates, key = { "web:${it.id}" }) { shortcut ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${shortcut.title} · Web app", modifier = Modifier.weight(1f).padding(vertical = 12.dp))
                                OutlinedButton(onClick = { onAdd(profile, WorkspaceItems.webKey(shortcut.id)) }) { Text("Add") }
                            }
                        }
                        items(candidates, key = { it.key }) { app ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(app.label, modifier = Modifier.weight(1f).padding(vertical = 12.dp))
                                OutlinedButton(onClick = { onAdd(profile, app.key) }) { Text("Add") }
                            }
                        }
                    }
                } else {
                    Text("Create a workspace to save application groups.")
                }
            }
        }
    }
}
