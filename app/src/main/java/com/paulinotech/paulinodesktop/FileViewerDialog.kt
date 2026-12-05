package com.paulinotech.paulinodesktop

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Lightweight built-in Quick Viewer for PDFs, images, and text files.
 * Uses only public Android APIs (PdfRenderer, BitmapFactory, ContentResolver) with bounded bitmap sizes
 * so low-RAM budget phones never hit OOM.
 */
@Composable
internal fun FileViewerDialog(
    entry: FolderEntry,
    onEditText: (FolderEntry) -> Unit,
    onOpenExternal: (FolderEntry) -> Unit,
    onShare: (FolderEntry) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val kind = remember(entry.uri, entry.name, entry.mimeType) { FileFormatting.previewKind(entry) }
    var loading by remember(entry.uri) { mutableStateOf(true) }
    var error by remember(entry.uri) { mutableStateOf<String?>(null) }
    var textBody by remember(entry.uri) { mutableStateOf<String?>(null) }
    var textTruncated by remember(entry.uri) { mutableStateOf(false) }
    var imageBitmap by remember(entry.uri) { mutableStateOf<ImageBitmap?>(null) }
    var pdfPageIndex by remember(entry.uri) { mutableIntStateOf(0) }
    var pdfPageCount by remember(entry.uri) { mutableIntStateOf(0) }

    LaunchedEffect(entry.uri, kind, pdfPageIndex) {
        loading = true
        error = null
        try {
            when (kind) {
                FileFormatting.PreviewKind.TEXT -> {
                    val result = withContext(Dispatchers.IO) { FolderListing.readText(context, entry.uri) }
                    if (result == null) error = "Could not read this file."
                    else {
                        textBody = result.first
                        textTruncated = result.second
                    }
                }
                FileFormatting.PreviewKind.IMAGE -> {
                    val decoded = withContext(Dispatchers.IO) { decodeBoundedImage(context, entry.uri, maxDim = 1280) }
                    if (decoded == null) error = "Could not decode this image."
                    else imageBitmap = decoded
                }
                FileFormatting.PreviewKind.PDF -> {
                    val rendered = withContext(Dispatchers.IO) { renderPdfPage(context, entry.uri, pdfPageIndex, maxWidth = 1100) }
                    if (rendered == null) error = "Could not render this PDF."
                    else {
                        imageBitmap = rendered.first
                        pdfPageCount = rendered.second
                    }
                }
                FileFormatting.PreviewKind.NONE -> {
                    error = "Built-in preview is not available for this file type."
                }
            }
        } catch (_: Exception) {
            error = "Could not preview ${entry.name}."
        } finally {
            loading = false
        }
    }

    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.94f).fillMaxHeight(0.9f).widthIn(max = 980.dp).desktopPointer(),
            shape = MaterialTheme.shapes.medium,
            tonalElevation = 8.dp
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(entry.name, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        val detail = buildList {
                            add(FileFormatting.badge(entry))
                            FileFormatting.size(entry.sizeBytes)?.let(::add)
                            if (kind == FileFormatting.PreviewKind.PDF && pdfPageCount > 0) {
                                add("Page ${pdfPageIndex + 1} of $pdfPageCount")
                            }
                        }.joinToString(" · ")
                        Text(detail, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (kind == FileFormatting.PreviewKind.TEXT) {
                            Button(onClick = { onClose(); onEditText(entry) }) { Text("Edit in Notes", maxLines = 1, softWrap = false) }
                        }
                        OutlinedButton(onClick = { onOpenExternal(entry) }) { Text("Open in app", maxLines = 1, softWrap = false) }
                        OutlinedButton(onClick = { onShare(entry) }) { Text("Share", maxLines = 1, softWrap = false) }
                        OutlinedButton(onClick = onClose) { Text("Close", maxLines = 1, softWrap = false) }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (kind == FileFormatting.PreviewKind.PDF) Color(0xFF1A1A1A) else MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f))
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        loading -> Text("Loading preview…", style = MaterialTheme.typography.bodyMedium)
                        error != null -> Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                        kind == FileFormatting.PreviewKind.TEXT -> {
                            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                                SelectionContainer {
                                    Text(
                                        textBody.orEmpty().ifEmpty { "(Empty file)" },
                                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace)
                                    )
                                }
                                if (textTruncated) {
                                    Text(
                                        "\nShowing the first 256 KB to keep memory low.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        imageBitmap != null -> {
                            Image(
                                bitmap = imageBitmap!!,
                                contentDescription = entry.name,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }

                if (kind == FileFormatting.PreviewKind.PDF && pdfPageCount > 1) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { if (pdfPageIndex > 0) pdfPageIndex-- },
                            enabled = pdfPageIndex > 0
                        ) { Text("← Previous") }
                        Text(
                            "  Page ${pdfPageIndex + 1} / $pdfPageCount  ",
                            style = MaterialTheme.typography.labelLarge
                        )
                        OutlinedButton(
                            onClick = { if (pdfPageIndex < pdfPageCount - 1) pdfPageIndex++ },
                            enabled = pdfPageIndex < pdfPageCount - 1
                        ) { Text("Next →") }
                    }
                }
            }
        }
    }
}

private fun decodeBoundedImage(context: Context, uriString: String, maxDim: Int): ImageBitmap? {
    val uri = Uri.parse(uriString)
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) } ?: return null
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sample = 1
    while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) {
        sample *= 2
    }
    val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
    return context.contentResolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream, null, decodeOpts)?.asImageBitmap()
    }
}

private fun renderPdfPage(context: Context, uriString: String, pageIndex: Int, maxWidth: Int): Pair<ImageBitmap, Int>? {
    val pfd = context.contentResolver.openFileDescriptor(Uri.parse(uriString), "r") ?: return null
    pfd.use { descriptor ->
        PdfRenderer(descriptor).use { renderer ->
            val count = renderer.pageCount
            if (count <= 0) return null
            val safeIndex = pageIndex.coerceIn(0, count - 1)
            renderer.openPage(safeIndex).use { page ->
                val scale = (maxWidth.toFloat() / page.width.coerceAtLeast(1)).coerceIn(0.5f, 2.0f)
                val width = (page.width * scale).toInt().coerceIn(1, maxWidth)
                val height = (page.height * scale).toInt().coerceIn(1, (maxWidth * 1.6f).toInt())
                val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                Canvas(bitmap).drawColor(AndroidColor.WHITE)
                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                return bitmap.asImageBitmap() to count
            }
        }
    }
}
