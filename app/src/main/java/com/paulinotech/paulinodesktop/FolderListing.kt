package com.paulinotech.paulinodesktop

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract

data class FolderEntry(val name: String, val uri: String)

internal object FolderListing {
    fun list(context: Context, treeUri: String): List<FolderEntry> {
        val root = Uri.parse(treeUri)
        val treeId = DocumentsContract.getTreeDocumentId(root)
        val children = DocumentsContract.buildChildDocumentsUriUsingTree(root, treeId)
        val found = mutableListOf<FolderEntry>()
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
                if (type == DocumentsContract.Document.MIME_TYPE_DIR) continue
                val name = if (nameAt >= 0) cursor.getString(nameAt).orEmpty() else ""
                val id = if (idAt >= 0) cursor.getString(idAt) else null
                if (name.isBlank() || id.isNullOrBlank()) continue
                val document = DocumentsContract.buildDocumentUriUsingTree(root, id)
                found += FolderEntry(name, document.toString())
            }
        }
        return found.sortedBy { it.name.lowercase() }
    }
}
