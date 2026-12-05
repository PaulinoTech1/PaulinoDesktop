package com.paulinotech.paulinodesktop

import android.app.Activity
import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.provider.DocumentsContract
import java.io.FileOutputStream
import java.io.OutputStream

/** Pure pagination and filename logic for exporting/printing offline Notes to PDF. */
internal object DocumentPdfLayout {
    const val PAGE_WIDTH_PT = 612   // 8.5 in @ 72 dpi
    const val PAGE_HEIGHT_PT = 792  // 11 in @ 72 dpi
    const val MARGIN_PT = 54
    const val DEFAULT_CHARS_PER_LINE = 76
    const val DEFAULT_LINES_PER_PAGE = 42

    fun pdfFileName(title: String): String {
        val base = ScratchpadPolicy.exportFileName(title)
            .removeSuffix(".txt")
            .removeSuffix(".TXT")
            .removeSuffix(".md")
            .removeSuffix(".MD")
            .trim()
            .ifEmpty { "Document" }
        return if (base.endsWith(".pdf", ignoreCase = true)) base else "$base.pdf"
    }

    fun wrapLines(body: String, maxCharsPerLine: Int = DEFAULT_CHARS_PER_LINE): List<String> {
        val limit = maxCharsPerLine.coerceAtLeast(16)
        val out = mutableListOf<String>()
        val paragraphs = body.replace("\r\n", "\n").replace('\r', '\n').split('\n')
        for (paragraph in paragraphs) {
            if (paragraph.isBlank()) {
                out += ""
                continue
            }
            var remaining = paragraph.trimEnd()
            while (remaining.length > limit) {
                val breakAt = remaining.lastIndexOf(' ', limit)
                if (breakAt > 0) {
                    out += remaining.substring(0, breakAt).trimEnd()
                    remaining = remaining.substring(breakAt + 1).trimStart()
                } else {
                    out += remaining.substring(0, limit)
                    remaining = remaining.substring(limit)
                }
            }
            out += remaining
        }
        return out
    }

    fun paginate(
        body: String,
        maxCharsPerLine: Int = DEFAULT_CHARS_PER_LINE,
        linesPerPage: Int = DEFAULT_LINES_PER_PAGE
    ): List<List<String>> {
        val wrapped = wrapLines(body, maxCharsPerLine)
        if (wrapped.isEmpty()) return listOf(emptyList())
        val perPage = linesPerPage.coerceAtLeast(1)
        return wrapped.chunked(perPage)
    }
}

/**
 * Generates clean multi-page PDFs from offline Notes using Android's built-in PdfDocument and PrintManager APIs.
 * Zero third-party libraries and zero extra permissions.
 */
internal object DocumentPdf {
    fun writePdf(title: String, body: String, output: OutputStream) {
        val pages = DocumentPdfLayout.paginate(body)
        val doc = PdfDocument()
        try {
            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK
                textSize = 18f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.DKGRAY
                textSize = 11.5f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            }
            val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.GRAY
                textSize = 9f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            }
            val cleanTitle = title.trim().ifEmpty { "Note" }
            pages.forEachIndexed { pageIndex, lines ->
                val info = PdfDocument.PageInfo.Builder(
                    DocumentPdfLayout.PAGE_WIDTH_PT,
                    DocumentPdfLayout.PAGE_HEIGHT_PT,
                    pageIndex + 1
                ).create()
                val page = doc.startPage(info)
                val canvas = page.canvas
                var y = DocumentPdfLayout.MARGIN_PT.toFloat() + 14f
                if (pageIndex == 0) {
                    canvas.drawText(cleanTitle.take(64), DocumentPdfLayout.MARGIN_PT.toFloat(), y, titlePaint)
                    y += 28f
                }
                for (line in lines) {
                    canvas.drawText(line, DocumentPdfLayout.MARGIN_PT.toFloat(), y, bodyPaint)
                    y += 15.5f
                }
                canvas.drawText(
                    "Page ${pageIndex + 1} of ${pages.size}",
                    DocumentPdfLayout.MARGIN_PT.toFloat(),
                    (DocumentPdfLayout.PAGE_HEIGHT_PT - 30).toFloat(),
                    footerPaint
                )
                doc.finishPage(page)
            }
            doc.writeTo(output)
        } finally {
            doc.close()
        }
    }

    fun exportToFolder(
        context: Context,
        treeUri: String,
        title: String,
        body: String,
        parentDocumentId: String? = null
    ): FolderEntry? {
        val fileName = DocumentPdfLayout.pdfFileName(title)
        val root = Uri.parse(treeUri)
        val parentId = parentDocumentId ?: DocumentsContract.getTreeDocumentId(root)
        val parentUri = DocumentsContract.buildDocumentUriUsingTree(root, parentId)
        val created = DocumentsContract.createDocument(
            context.contentResolver,
            parentUri,
            "application/pdf",
            fileName
        ) ?: return null
        context.contentResolver.openOutputStream(created, "wt")?.use { out ->
            writePdf(title, body, out)
        }
        val docId = DocumentsContract.getDocumentId(created)
        return FolderEntry(
            name = fileName,
            uri = created.toString(),
            folder = false,
            documentId = docId,
            lastModified = System.currentTimeMillis(),
            mimeType = "application/pdf"
        )
    }

    /** Opens Android's native Print / Save as PDF dialog for any offline note. */
    fun print(activity: Activity, title: String, body: String): Boolean {
        val manager = activity.getSystemService(PrintManager::class.java) ?: return false
        val jobName = title.trim().ifEmpty { "Paulino Desktop Note" }
        val fileName = DocumentPdfLayout.pdfFileName(jobName)
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val pageCount = DocumentPdfLayout.paginate(body).size.coerceAtLeast(1)
                val info = PrintDocumentInfo.Builder(fileName)
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(pageCount)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onWriteCancelled()
                    return
                }
                try {
                    FileOutputStream(destination.fileDescriptor).use { out ->
                        writePdf(jobName, body, out)
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (error: Exception) {
                    callback.onWriteFailed(error.message ?: "Could not create PDF")
                }
            }
        }
        manager.print(jobName, adapter, PrintAttributes.Builder().build())
        return true
    }
}
