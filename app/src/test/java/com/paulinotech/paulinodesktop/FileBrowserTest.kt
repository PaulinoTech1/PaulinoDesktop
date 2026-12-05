package com.paulinotech.paulinodesktop

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FileBrowserTest {
    @Test fun formatsSizesAndBadges() {
        assertNull(FileFormatting.size(-1L))
        assertEquals("512 B", FileFormatting.size(512L))
        assertEquals("2.0 KB", FileFormatting.size(2048L))
        assertEquals("1.5 MB", FileFormatting.size((1.5 * 1024 * 1024).toLong()))

        assertEquals("DIR", FileFormatting.badge(FolderEntry("School", "u1", folder = true)))
        assertEquals("PDF", FileFormatting.badge(FolderEntry("resume.pdf", "u2", folder = false)))
        assertEquals("TXT", FileFormatting.badge(FolderEntry("README", "u3", folder = false, mimeType = "text/plain")))
    }

    @Test fun sortsAndFiltersKeepingFoldersFirst() {
        val entries = listOf(
            FolderEntry("zeta.txt", "u1", folder = false, sizeBytes = 100L, lastModified = 50L),
            FolderEntry("Docs", "u2", folder = true, sizeBytes = 0L, lastModified = 10L),
            FolderEntry("alpha.pdf", "u3", folder = false, sizeBytes = 5000L, lastModified = 200L)
        )
        assertEquals(listOf("Docs", "alpha.pdf", "zeta.txt"), FileFormatting.sort(entries, FileSort.NAME).map { it.name })
        assertEquals(listOf("Docs", "alpha.pdf", "zeta.txt"), FileFormatting.sort(entries, FileSort.MODIFIED).map { it.name })
        assertEquals(listOf("Docs", "alpha.pdf", "zeta.txt"), FileFormatting.sort(entries, FileSort.SIZE).map { it.name })
        assertEquals(listOf("alpha.pdf"), FileFormatting.filter(entries, "pdf").map { it.name })
    }

    @Test fun leftAndRightSnapBoundsSplitMonitorCleanly() {
        val left = WindowLayout.leftHalf(0, 0, 1920, 1080)
        val right = WindowLayout.rightHalf(0, 0, 1920, 1080)
        assertTrue(left.left > 0 && left.top > 0)
        assertTrue(right.right < 1920 && right.bottom < 1080)
        assertTrue(left.right < right.left)
        assertEquals(left.right - left.left, right.right - right.left)
        assertEquals(left.top, right.top)
        assertEquals(left.bottom, right.bottom)
    }

    @Test fun classifiesPreviewKindsAndMixedWorkspaces() {
        assertEquals(FileFormatting.PreviewKind.PDF, FileFormatting.previewKind(FolderEntry("book.pdf", "u1")))
        assertEquals(FileFormatting.PreviewKind.IMAGE, FileFormatting.previewKind(FolderEntry("photo.JPG", "u2")))
        assertEquals(FileFormatting.PreviewKind.TEXT, FileFormatting.previewKind(FolderEntry("notes.md", "u3")))
        assertEquals(FileFormatting.PreviewKind.NONE, FileFormatting.previewKind(FolderEntry("archive.zip", "u4")))
        assertEquals(FileFormatting.PreviewKind.NONE, FileFormatting.previewKind(FolderEntry("Folder", "u5", folder = true)))
        assertTrue(FileFormatting.isEditableText(FolderEntry("essay.txt", "u6")))

        val key = WorkspaceItems.webKey("preset-docs")
        assertTrue(WorkspaceItems.isWebKey(key))
        assertEquals("preset-docs", WorkspaceItems.webId(key))
        assertEquals(null, WorkspaceItems.webId("0:com.android.chrome/.Main"))

        val mixed = listOf(WorkspaceProfile("study", "Study", listOf("0:com.android.chrome/.Main", key)))
        assertEquals(mixed, WorkspaceCodec.decode(WorkspaceCodec.encode(mixed)))
    }
}
