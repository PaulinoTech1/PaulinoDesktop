package com.paulinotech.paulinodesktop

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import java.util.Locale

data class FolderEntry(
    val name: String,
    val uri: String,
    val folder: Boolean = false,
    val documentId: String = "",
    val sizeBytes: Long = -1L,
    val lastModified: Long = 0L,
    val mimeType: String = ""
)

data class FolderContents(val entries: List<FolderEntry>, val truncated: Boolean)

/** Breadcrumb entry for navigating subfolders inside the chosen SAF folder. */
data class FolderCrumb(val name: String, val documentId: String)

enum class FileSort(val label: String) {
    NAME("Name"),
    MODIFIED("Newest"),
    SIZE("Size")
}

internal object FileFormatting {
    fun size(bytes: Long): String? {
        if (bytes < 0L) return null
        return when {
            bytes < 1024L -> "$bytes B"
            bytes < 1024L * 1024L -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
            bytes < 1024L * 1024L * 1024L -> String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
            else -> String.format(Locale.US, "%.1f GB", bytes / (1024.0 * 1024.0 * 1024.0))
        }
    }

    fun badge(entry: FolderEntry): String {
        if (entry.folder) return "DIR"
        val ext = entry.name.substringAfterLast('.', "").uppercase(Locale.US)
        if (ext.isNotEmpty() && ext.length <= 5 && ext != entry.name.uppercase(Locale.US)) return ext
        val mime = entry.mimeType.lowercase(Locale.US)
        return when {
            mime.startsWith("image/") -> "IMG"
            mime.startsWith("video/") -> "VID"
            mime.startsWith("audio/") -> "AUD"
            mime == "application/pdf" -> "PDF"
            mime.startsWith("text/") -> "TXT"
            else -> "FILE"
        }
    }

    fun sort(entries: List<FolderEntry>, sort: FileSort): List<FolderEntry> = when (sort) {
        FileSort.NAME -> entries.sortedWith(compareBy<FolderEntry>({ !it.folder }, { it.name.lowercase(Locale.US) }))
        FileSort.MODIFIED -> entries.sortedWith(compareBy<FolderEntry>({ !it.folder }, { -it.lastModified }, { it.name.lowercase(Locale.US) }))
        FileSort.SIZE -> entries.sortedWith(compareBy<FolderEntry>({ !it.folder }, { -it.sizeBytes }, { it.name.lowercase(Locale.US) }))
    }

    fun filter(entries: List<FolderEntry>, query: String, sort: FileSort = FileSort.NAME): List<FolderEntry> {
        val needle = query.trim().lowercase(Locale.US)
        val filtered = if (needle.isEmpty()) entries else entries.filter { it.name.lowercase(Locale.US).contains(needle) }
        return sort(filtered, sort)
    }
}

internal object FolderListing {
    fun rootDocumentId(treeUri: String): String =
        DocumentsContract.getTreeDocumentId(Uri.parse(treeUri))

    fun list(
        context: Context,
        treeUri: String,
        limit: Int = ResourceBudget.FOLDER_LIMIT,
        documentId: String? = null
    ): FolderContents {
        val root = Uri.parse(treeUri)
        val targetId = documentId ?: DocumentsContract.getTreeDocumentId(root)
        val children = DocumentsContract.buildChildDocumentsUriUsingTree(root, targetId)
        val found = mutableListOf<FolderEntry>()
        var truncated = false
        context.contentResolver.query(
            children,
            arrayOf(
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_MIME_TYPE,
                DocumentsContract.Document.COLUMN_SIZE,
                DocumentsContract.Document.COLUMN_LAST_MODIFIED
            ),
            null,
            null,
            null
        )?.use { cursor ->
            val nameAt = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            val idAt = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            val typeAt = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
            val sizeAt = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
            val modifiedAt = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)
            while (cursor.moveToNext()) {
                val type = if (typeAt >= 0) cursor.getString(typeAt).orEmpty() else ""
                val folder = type == DocumentsContract.Document.MIME_TYPE_DIR
                val name = if (nameAt >= 0) cursor.getString(nameAt).orEmpty() else ""
                val id = if (idAt >= 0) cursor.getString(idAt) else null
                if (name.isBlank() || id.isNullOrBlank()) continue
                if (found.size >= limit) {
                    truncated = true
                    break
                }
                val size = if (sizeAt >= 0 && !cursor.isNull(sizeAt)) cursor.getLong(sizeAt) else -1L
                val modified = if (modifiedAt >= 0 && !cursor.isNull(modifiedAt)) cursor.getLong(modifiedAt) else 0L
                val document = DocumentsContract.buildDocumentUriUsingTree(root, id)
                found += FolderEntry(name, document.toString(), folder, id, size, modified, type)
            }
        }
        return FolderContents(FileFormatting.sort(found, FileSort.NAME), truncated)
    }

    /** Creates a subfolder inside [parentDocumentId] (or root if null) when write access was granted. */
    fun createFolder(context: Context, treeUri: String, name: String, parentDocumentId: String? = null): FolderEntry? {
        val clean = name.trim()
        if (clean.isEmpty()) return null
        val root = Uri.parse(treeUri)
        val parentId = parentDocumentId ?: DocumentsContract.getTreeDocumentId(root)
        val parentUri = DocumentsContract.buildDocumentUriUsingTree(root, parentId)
        val created = DocumentsContract.createDocument(
            context.contentResolver,
            parentUri,
            DocumentsContract.Document.MIME_TYPE_DIR,
            clean
        ) ?: return null
        val docId = DocumentsContract.getDocumentId(created)
        return FolderEntry(clean, created.toString(), folder = true, documentId = docId, mimeType = DocumentsContract.Document.MIME_TYPE_DIR)
    }

    /** Creates a UTF-8 plain text file in [parentDocumentId] (or root if null) and writes [content]. */
    fun createTextFile(
        context: Context,
        treeUri: String,
        fileName: String,
        content: String,
        parentDocumentId: String? = null
    ): FolderEntry? {
        val clean = fileName.trim()
        if (clean.isEmpty()) return null
        val root = Uri.parse(treeUri)
        val parentId = parentDocumentId ?: DocumentsContract.getTreeDocumentId(root)
        val parentUri = DocumentsContract.buildDocumentUriUsingTree(root, parentId)
        val created = DocumentsContract.createDocument(
            context.contentResolver,
            parentUri,
            "text/plain",
            clean
        ) ?: return null
        context.contentResolver.openOutputStream(created, "wt")?.use { out ->
            out.write(content.toByteArray(Charsets.UTF_8))
        }
        val docId = DocumentsContract.getDocumentId(created)
        return FolderEntry(
            name = clean,
            uri = created.toString(),
            folder = false,
            documentId = docId,
            sizeBytes = content.toByteArray(Charsets.UTF_8).size.toLong(),
            lastModified = System.currentTimeMillis(),
            mimeType = "text/plain"
        )
    }
}
