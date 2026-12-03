package com.paulinotech.paulinodesktop

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract

data class FolderEntry(val name: String, val uri: String, val folder: Boolean = false)

data class FolderContents(val entries: List<FolderEntry>, val truncated: Boolean)

internal object FolderListing {
    fun list(context: Context, treeUri: String, limit: Int = ResourceBudget.FOLDER_LIMIT): FolderContents {
        val root = Uri.parse(treeUri)
        val treeId = DocumentsContract.getTreeDocumentId(root)
        val children = DocumentsContract.buildChildDocumentsUriUsingTree(root, treeId)
        val found = mutableListOf<FolderEntry>()
        var truncated = false
        context.contentResolver.query(
            children,
            arrayOf(
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_MIME_TYPE
            ),
            null,
            null,
            null
        )?.use { cursor ->
            val nameAt = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            val idAt = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            val typeAt = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
            while (cursor.moveToNext()) {
                val type = if (typeAt >= 0) cursor.getString(typeAt) else null
                val folder = type == DocumentsContract.Document.MIME_TYPE_DIR
                val name = if (nameAt >= 0) cursor.getString(nameAt).orEmpty() else ""
                val id = if (idAt >= 0) cursor.getString(idAt) else null
                if (name.isBlank() || id.isNullOrBlank()) continue
                if (found.size >= limit) {
                    truncated = true
                    break
                }
                val document = DocumentsContract.buildDocumentUriUsingTree(root, id)
                found += FolderEntry(name, document.toString(), folder)
            }
        }
        // One level only: subfolders are listed, not opened here. Folders first, then files, each by name.
        return FolderContents(found.sortedWith(compareBy({ !it.folder }, { it.name.lowercase() })), truncated)
    }
}
