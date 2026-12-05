package com.paulinotech.paulinodesktop

import android.view.KeyEvent as AndroidKeyEvent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

data class PaletteResult(
    val id: String,
    val title: String,
    val detail: String,
    val action: () -> Unit
)

@Composable
fun CommandPalette(
    query: String,
    onQueryChange: (String) -> Unit,
    onAppendChar: (Char) -> Unit = { onQueryChange(query + it) },
    onBackspace: () -> Unit = { if (query.isNotEmpty()) onQueryChange(query.dropLast(1)) },
    results: List<PaletteResult>,
    selectedIndex: Int,
    onMoveSelection: (Int) -> Unit,
    focusRequester: FocusRequester,
    onDismiss: () -> Unit,
    onSelect: (PaletteResult) -> Unit,
    footnote: String? = null,
    nanoEnabled: Boolean = false
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.9f).widthIn(max = 700.dp).desktopPointer(),
            shape = MaterialTheme.shapes.medium,
            tonalElevation = 8.dp
        ) {
            val hardwareKeyboard = LocalConfiguration.current.keyboard != android.content.res.Configuration.KEYBOARD_NOKEYS
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Command palette", style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    placeholder = { Text("Apps, files, web apps, math (15% of 80), or units (10 km to mi)") },
                    readOnly = hardwareKeyboard,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { results.getOrNull(selectedIndex)?.let(onSelect) }),
                    modifier = Modifier.fillMaxWidth().focusRequester(focusRequester).onPreviewKeyEvent { event ->
                        if (event.type != KeyEventType.KeyDown) false
                        else when {
                            event.key == Key.DirectionDown -> { onMoveSelection(1); true }
                            event.key == Key.DirectionUp -> { onMoveSelection(-1); true }
                            event.key == Key.Enter || event.key == Key.NumPadEnter -> {
                                results.getOrNull(selectedIndex)?.let(onSelect)
                                true
                            }
                            event.key == Key.Escape || (event.isCtrlPressed && event.key == Key.Spacebar) -> {
                                onDismiss()
                                true
                            }
                            hardwareKeyboard && event.type == KeyEventType.KeyDown -> {
                                val native = event.nativeKeyEvent
                                val code = native.unicodeChar
                                when {
                                    native.isCtrlPressed || native.isAltPressed || native.isMetaPressed -> false
                                    native.keyCode == AndroidKeyEvent.KEYCODE_DEL -> {
                                        onBackspace()
                                        true
                                    }
                                    code != 0 && !Character.isISOControl(code) -> {
                                        onAppendChar(code.toChar())
                                        true
                                    }
                                    else -> false
                                }
                            }
                            else -> false
                        }
                    }
                )
                Text(
                    if (nanoEnabled) "↑ ↓ select   Enter run   Esc close   A full sentence asks Gemini Nano" else "↑ ↓ select   Enter run   Esc close",
                    style = MaterialTheme.typography.labelSmall
                )
                footnote?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                LazyColumn {
                    itemsIndexed(results, key = { _, result -> result.id }) { index, result ->
                        val interaction = remember(result.id) { MutableInteractionSource() }
                        val hovered by interaction.collectIsHoveredAsState()
                        val rowInk = if (index == selectedIndex) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                        val rowMuted = if (index == selectedIndex) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = when {
                                index == selectedIndex -> MaterialTheme.colorScheme.primaryContainer
                                hovered -> MaterialTheme.colorScheme.secondaryContainer
                                else -> Color.Transparent
                            },
                            contentColor = rowInk
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().pointerHoverIcon(PointerIcon.Hand).clickable(
                                    interactionSource = interaction,
                                    indication = null
                                ) { onSelect(result) }.padding(10.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(result.title, color = rowInk, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(result.detail, color = rowMuted, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
                if (results.isEmpty()) Text("No matching apps or commands")
            }
        }
    }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }
}
