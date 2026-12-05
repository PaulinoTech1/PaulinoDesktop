package com.paulinotech.paulinodesktop

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DocumentPdfLayoutTest {
    @Test fun generatesSafePdfFileNames() {
        assertEquals("Resume.pdf", DocumentPdfLayout.pdfFileName("Resume"))
        assertEquals("Essay.pdf", DocumentPdfLayout.pdfFileName("Essay.txt"))
        assertEquals("Notes.pdf", DocumentPdfLayout.pdfFileName("Notes.md"))
        assertEquals("Report 2026.pdf", DocumentPdfLayout.pdfFileName("Report/2026:*?"))
        assertEquals("Note.pdf", DocumentPdfLayout.pdfFileName("   "))
    }

    @Test fun wrapsLongParagraphsAndPaginates() {
        val text = List(90) { i -> "Line $i with enough words to represent a realistic laptop document paragraph." }.joinToString("\n")
        val pages = DocumentPdfLayout.paginate(text, maxCharsPerLine = 40, linesPerPage = 20)
        assertTrue(pages.size >= 5)
        assertTrue(pages.all { page -> page.size <= 20 && page.all { it.length <= 40 } })
    }

    @Test fun handlesEmptyDocumentAsOnePage() {
        val pages = DocumentPdfLayout.paginate("")
        assertEquals(1, pages.size)
    }
}
