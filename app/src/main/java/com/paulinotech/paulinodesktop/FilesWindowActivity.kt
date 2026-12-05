package com.paulinotech.paulinodesktop

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Standalone resizable multi-window Activity for Paulino Files.
 * Allows browsing SAF folders, previewing PDFs/images/text, and launching files side by side with other windows.
 */
class FilesWindowActivity : ComponentActivity() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private lateinit var pinnedFoldersRepository: PinnedFoldersRepository
    private lateinit var appearanceRepository: AppearanceRepository

    private var themeMode by mutableStateOf(ThemeMode.DARK)
    private var pinnedFolders by mutableStateOf<List<PinnedFolder>>(emptyList())
    private var activeUri by mutableStateOf<String?>(null)
    private var activeName by mutableStateOf<String?>(null)
    private var crumbs by mutableStateOf<List<FolderCrumb>>(emptyList())
    private var entries by mutableStateOf<List<FolderEntry>>(emptyList())
    private var loading by mutableStateOf(false)
    private var previewEntry by mutableStateOf<FolderEntry?>(null)
    private var statusMessage by mutableStateOf<String?>(null)

    private val folderPicker = registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri == null) return@registerForActivityResult
        try {
            contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
        } catch (_: SecurityException) {
            // Read-only providers may only grant read access.
        }
        val uriText = uri.toString()
        val label = uri.lastPathSegment?.substringAfterLast(':')?.substringAfterLast('/')?.ifBlank { "Folder" } ?: "Folder"
        scope.launch { pinnedFoldersRepository.add(uriText, label) }
        selectRoot(uriText, label)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pinnedFoldersRepository = PinnedFoldersRepository(applicationContext)
        appearanceRepository = AppearanceRepository(applicationContext)

        val initialUri = intent?.getStringExtra(DesktopWindows.EXTRA_FOLDER_URI)
        val initialName = intent?.getStringExtra(DesktopWindows.EXTRA_FOLDER_NAME)
        if (!initialUri.isNullOrBlank()) {
            selectRoot(initialUri, initialName ?: "Folder")
        }

        scope.launch {
            appearanceRepository.themeMode.collect { themeMode = it }
        }
        scope.launch {
            pinnedFoldersRepository.folders.collect { folders ->
                pinnedFolders = folders
                if (activeUri == null && folders.isNotEmpty()) {
                    selectRoot(folders.first().uri, folders.first().name)
                }
            }
        }

        setContent {
            val dark = when (themeMode) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }
            var query by remember(crumbs) { mutableStateOf("") }
            var sort by remember { mutableStateOf(FileSort.NAME) }
            val shown = remember(entries, query, sort) { FileFormatting.filter(entries, query, sort) }

            MaterialTheme(colorScheme = if (dark) darkColorScheme() else lightColorScheme()) {
                Surface(modifier = Modifier.fillMaxSize().desktopPointer()) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Paulino Files", style = MaterialTheme.typography.titleLarge)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { folderPicker.launch(null) }) { Text("Pin folder") }
                                OutlinedButton(onClick = { reloadCurrent() }, enabled = activeUri != null) { Text("Refresh") }
                                OutlinedButton(onClick = { finish() }) { Text("Close") }
                            }
                        }

                        if (pinnedFolders.isNotEmpty()) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(pinnedFolders, key = { it.uri }) { folder ->
                                    if (folder.uri == activeUri) {
                                        Button(onClick = { selectRoot(folder.uri, folder.name) }) { Text(folder.name) }
                                    } else {
                                        OutlinedButton(onClick = { selectRoot(folder.uri, folder.name) }) { Text(folder.name) }
                                    }
                                }
                            }
                        }

                        if (crumbs.isNotEmpty()) {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                itemsIndexed(crumbs) { index, crumb ->
                                    TextButton(onClick = { navigateCrumb(index) }) {
                                        Text(if (index == crumbs.lastIndex) crumb.name else "${crumb.name} /")
                                    }
                                }
                            }
                        }

                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            placeholder = { Text("Filter files in ${activeName ?: "folder"}") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        statusMessage?.let { msg ->
                            Text(msg, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        }

                        if (activeUri == null) {
                            Text("Choose a folder (Documents, Downloads, or a Syncthing/rclone provider) to start browsing.")
                        } else if (loading) {
                            Text("Loading files…")
                        } else {
                            LazyColumn(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                items(shown, key = { it.uri }) { entry ->
                                    Surface(
                                        tonalElevation = 2.dp,
                                        shape = MaterialTheme.shapes.small,
                                        modifier = Modifier.fillMaxWidth().clickable { handleEntryClick(entry) }
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(entry.name, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                val details = listOfNotNull(
                                                    FileFormatting.badge(entry),
                                                    FileFormatting.size(entry.sizeBytes)
                                                ).joinToString(" · ")
                                                Text(details, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                if (!entry.folder && FileFormatting.previewKind(entry) != FileFormatting.PreviewKind.NONE) {
                                                    TextButton(onClick = { previewEntry = entry }) { Text("Preview") }
                                                }
                                                if (!entry.folder) {
                                                    TextButton(onClick = { openExternal(entry) }) { Text("Open") }
                                                    TextButton(onClick = { shareEntry(entry) }) { Text("Share") }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    previewEntry?.let { entry ->
                        FileViewerDialog(
                            entry = entry,
                            onEditText = { openExternal(it) },
                            onOpenExternal = ::openExternal,
                            onShare = ::shareEntry,
                            onClose = { previewEntry = null }
                        )
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun selectRoot(uri: String, name: String) {
        activeUri = uri
        activeName = name
        val rootId = try {
            FolderListing.rootDocumentId(uri)
        } catch (_: RuntimeException) {
            return
        }
        crumbs = listOf(FolderCrumb(name, rootId))
        reloadCurrent()
    }

    private fun navigateCrumb(index: Int) {
        if (index !in crumbs.indices) return
        crumbs = crumbs.take(index + 1)
        reloadCurrent()
    }

    private fun reloadCurrent() {
        val tree = activeUri ?: return
        val docId = crumbs.lastOrNull()?.documentId
        loading = true
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                try {
                    FolderListing.list(applicationContext, tree, documentId = docId)
                } catch (_: RuntimeException) {
                    null
                }
            }
            loading = false
            if (result == null) {
                statusMessage = "Could not read folder. Re-select it to refresh access."
                entries = emptyList()
            } else {
                entries = result.entries
                statusMessage = null
            }
        }
    }

    private fun handleEntryClick(entry: FolderEntry) {
        if (entry.folder) {
            crumbs = crumbs + FolderCrumb(entry.name, entry.documentId)
            reloadCurrent()
        } else if (FileFormatting.previewKind(entry) != FileFormatting.PreviewKind.NONE) {
            previewEntry = entry
        } else {
            openExternal(entry)
        }
    }

    private fun openExternal(entry: FolderEntry) {
        val view = Intent(Intent.ACTION_VIEW)
            .setDataAndType(Uri.parse(entry.uri), entry.mimeType.ifBlank { "*/*" })
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            startActivity(view)
        } catch (_: RuntimeException) {
            statusMessage = "No installed app can open ${entry.name}."
        }
    }

    private fun shareEntry(entry: FolderEntry) {
        val share = Intent(Intent.ACTION_SEND)
            .setType(entry.mimeType.ifBlank { "*/*" })
            .putExtra(Intent.EXTRA_STREAM, Uri.parse(entry.uri))
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        try {
            startActivity(Intent.createChooser(share, "Share ${entry.name}"))
        } catch (_: RuntimeException) {
            statusMessage = "No share target available."
        }
    }
}
