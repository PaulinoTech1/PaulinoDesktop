package com.paulinotech.paulinodesktop

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WebShortcutsTest {
    @Test fun normalizesValidUrlsAndRejectsUnsafeSchemes() {
        assertEquals("https://docs.google.com", WebShortcutPolicy.normalizeUrl("docs.google.com"))
        assertEquals("http://example.org/notes", WebShortcutPolicy.normalizeUrl("http://example.org/notes"))
        assertNull(WebShortcutPolicy.normalizeUrl("javascript:alert(1)"))
        assertNull(WebShortcutPolicy.normalizeUrl("file:///etc/passwd"))
        assertNull(WebShortcutPolicy.normalizeUrl("data:text/html,hi"))
        assertNull(WebShortcutPolicy.normalizeUrl("not a url"))
        assertNull(WebShortcutPolicy.normalizeUrl("localhost"))
    }

    @Test fun formatsHostAndDefaultTitles() {
        assertEquals("wikipedia.org", WebShortcutPolicy.hostLabel("https://www.wikipedia.org/wiki/Laptop"))
        assertEquals("Wikipedia", WebShortcutPolicy.defaultTitle("https://www.wikipedia.org"))
    }

    @Test fun codecRoundTripsAndDropsMalformedLines() {
        val original = listOf(
            WebShortcut("1", "Google Docs", "https://docs.google.com"),
            WebShortcut("2", "School | Portal", "https://school.example.edu/login")
        )
        val encoded = WebShortcutCodec.encode(original) + "\nbad-line\n"
        assertEquals(original, WebShortcutCodec.decode(encoded))
    }
}
