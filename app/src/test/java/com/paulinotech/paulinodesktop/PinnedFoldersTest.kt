package com.paulinotech.paulinodesktop

import org.junit.Assert.assertEquals
import org.junit.Test

class PinnedFoldersTest {
    @Test fun addsPromotesDuplicatesCapsAtLimitAndRemoves() {
        var list = emptyList<PinnedFolder>()
        repeat(6) { i -> list = PinnedFoldersPolicy.addOrUpdate(list, "content://tree/$i", "Folder $i") }
        assertEquals(PinnedFoldersPolicy.LIMIT, list.size)
        assertEquals("Folder 5", list.first().name)

        list = PinnedFoldersPolicy.addOrUpdate(list, "content://tree/3", "School")
        assertEquals("School", list.first().name)
        assertEquals(PinnedFoldersPolicy.LIMIT, list.size)

        list = PinnedFoldersPolicy.remove(list, "content://tree/3")
        assertEquals(PinnedFoldersPolicy.LIMIT - 1, list.size)
    }

    @Test fun codecRoundTripsAndDropsMalformedLines() {
        val original = listOf(
            PinnedFolder("content://com.android.externalstorage.documents/tree/primary%3ADocuments", "Documents"),
            PinnedFolder("content://com.android.externalstorage.documents/tree/primary%3ADownload", "Downloads | PDF")
        )
        val encoded = PinnedFoldersCodec.encode(original) + "\ncorrupted\n"
        assertEquals(original, PinnedFoldersCodec.decode(encoded))
    }
}
