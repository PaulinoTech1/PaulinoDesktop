package com.paulinotech.paulinodesktop

import org.junit.Assert.assertEquals
import org.junit.Test

class ScratchpadTest {
    @Test fun countsWordsAndCharsCleanly() {
        assertEquals(0, ScratchpadPolicy.wordCount("   "))
        assertEquals(1, ScratchpadPolicy.wordCount("Hello"))
        assertEquals("1 word · 5 chars", ScratchpadPolicy.statsLabel("Hello"))
        assertEquals("3 words · 16 chars", ScratchpadPolicy.statsLabel("Phone as laptop!"))
    }

    @Test fun buildsSafeExportFilenames() {
        assertEquals("Homework.txt", ScratchpadPolicy.exportFileName("Homework"))
        assertEquals("notes.md", ScratchpadPolicy.exportFileName("notes.md"))
        assertEquals("Resume Draft.txt", ScratchpadPolicy.exportFileName("Resume/Draft:*?"))
        assertEquals("Note.txt", ScratchpadPolicy.exportFileName("   "))
    }

    @Test fun codecRoundTripsMultilineNotes() {
        val notes = listOf(
            ScratchNote("a", "Essay", "Line 1\nLine 2 | with pipes", 123456L),
            ScratchNote("b", "Groceries", "Rice, beans", 999L)
        )
        val decoded = ScratchpadCodec.decode(ScratchpadCodec.encode(notes))
        assertEquals(notes, decoded)
    }
}
