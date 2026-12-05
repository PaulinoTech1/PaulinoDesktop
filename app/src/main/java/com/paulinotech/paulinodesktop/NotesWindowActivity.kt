package com.paulinotech.paulinodesktop

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * Standalone resizable multi-window Activity for Paulino Notes.
 * Runs in its own freeform window on external displays so Notes can stay side by side with a browser, PDF, or Files.
 */
class NotesWindowActivity : ComponentActivity() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private lateinit var scratchpadRepository: ScratchpadRepository
    private lateinit var appearanceRepository: AppearanceRepository

    private var notes by mutableStateOf(listOf(ScratchpadPolicy.defaultNote))
    private var selectedId by mutableStateOf<String?>(null)
    private var themeMode by mutableStateOf(ThemeMode.DARK)
    private var statusMessage by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        scratchpadRepository = ScratchpadRepository(applicationContext)
        appearanceRepository = AppearanceRepository(applicationContext)
        selectedId = intent?.getStringExtra(DesktopWindows.EXTRA_NOTE_ID)

        scope.launch {
            scratchpadRepository.notes.collect { loaded ->
                notes = loaded
                if (selectedId == null || loaded.none { it.id == selectedId }) {
                    selectedId = loaded.firstOrNull()?.id
                }
            }
        }
        scope.launch {
            appearanceRepository.themeMode.collect { themeMode = it }
        }

        setContent {
            val dark = when (themeMode) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }
            val colors = if (dark) darkColorScheme() else lightColorScheme()
            val active = notes.firstOrNull { it.id == selectedId } ?: notes.firstOrNull() ?: ScratchpadPolicy.defaultNote
            var titleDraft by remember(active.id) { mutableStateOf(active.title) }
            var bodyDraft by remember(active.id) { mutableStateOf(active.body) }

            LaunchedEffect(active.id, active.title) {
                if (titleDraft != active.title && titleDraft.isEmpty()) titleDraft = active.title
            }

            fun persistCurrent() {
                val cleanTitle = titleDraft.trim().ifEmpty { "Untitled" }
                if (cleanTitle != active.title || bodyDraft != active.body) {
                    saveNote(active.id, cleanTitle, bodyDraft)
                }
            }

            MaterialTheme(colorScheme = colors) {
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
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Paulino Notes", style = MaterialTheme.typography.titleLarge)
                                Text(
                                    "Multi-window scratchpad · ${ScratchpadPolicy.statsLabel(bodyDraft)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { persistCurrent(); createNote() },
                                    enabled = notes.size < ScratchpadPolicy.LIMIT
                                ) { Text("New note", maxLines = 1, softWrap = false) }
                                OutlinedButton(onClick = { persistCurrent(); finish() }) {
                                    Text("Close", maxLines = 1, softWrap = false)
                                }
                            }
                        }

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(notes, key = { it.id }) { note ->
                                if (note.id == active.id) {
                                    Button(onClick = { persistCurrent(); selectedId = note.id }) {
                                        Text(note.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                } else {
                                    OutlinedButton(onClick = { persistCurrent(); selectedId = note.id }) {
                                        Text(note.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }

                        OutlinedTextField(
                            value = titleDraft,
                            onValueChange = { titleDraft = it },
                            label = { Text("Title") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = bodyDraft,
                            onValueChange = { bodyDraft = it },
                            label = { Text("Note") },
                            modifier = Modifier.fillMaxWidth().weight(1f)
                        )

                        statusMessage?.let { msg ->
                            Text(msg, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(onClick = { persistCurrent(); statusMessage = "Saved." }) { Text("Save") }
                            OutlinedButton(onClick = { copyText(bodyDraft) }) { Text("Copy") }
                            OutlinedButton(onClick = { shareText(titleDraft.trim().ifEmpty { "Note" }, bodyDraft) }) { Text("Share") }
                            if (notes.size > 1) {
                                TextButton(onClick = { deleteNote(active.id) }) { Text("Delete") }
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun createNote() {
        val id = "note-" + UUID.randomUUID().toString().take(8)
        val created = ScratchNote(id = id, title = "Note ${notes.size + 1}", body = "", updatedAt = System.currentTimeMillis())
        selectedId = id
        scope.launch {
            scratchpadRepository.update { current -> listOf(created) + current }
        }
    }

    private fun saveNote(id: String, title: String, body: String) {
        val now = System.currentTimeMillis()
        scope.launch {
            scratchpadRepository.update { current ->
                current.map { if (it.id == id) it.copy(title = title, body = body, updatedAt = now) else it }
            }
        }
    }

    private fun deleteNote(id: String) {
        scope.launch {
            scratchpadRepository.update { current -> current.filterNot { it.id == id } }
            statusMessage = "Deleted note."
        }
    }

    private fun copyText(text: String) {
        val manager = getSystemService(ClipboardManager::class.java) ?: return
        manager.setPrimaryClip(ClipData.newPlainText("Paulino Notes", text))
        statusMessage = "Copied to clipboard."
    }

    private fun shareText(title: String, body: String) {
        val share = Intent(Intent.ACTION_SEND)
            .setType("text/plain")
            .putExtra(Intent.EXTRA_SUBJECT, title)
            .putExtra(Intent.EXTRA_TEXT, body)
        try {
            startActivity(Intent.createChooser(share, "Share note"))
        } catch (_: RuntimeException) {
            statusMessage = "No share target available."
        }
    }
}
