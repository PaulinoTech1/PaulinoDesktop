package com.paulinotech.paulinodesktop

import org.junit.Assert.assertEquals
import org.junit.Test

class PinnedSnippetsTest {
    @Test fun addsDeduplicatesAndCapsAtLimit() {
        var list = emptyList<String>()
        repeat(10) { i -> list = PinnedSnippetsPolicy.add(list, "snippet $i") }
        assertEquals(PinnedSnippetsPolicy.LIMIT, list.size)
        assertEquals("snippet 9", list.first())

        list = PinnedSnippetsPolicy.add(list, "snippet 5")
        assertEquals("snippet 5", list.first())
        assertEquals(PinnedSnippetsPolicy.LIMIT, list.size)

        list = PinnedSnippetsPolicy.remove(list, "snippet 5")
        assertEquals(PinnedSnippetsPolicy.LIMIT - 1, list.size)
    }

    @Test fun codecRoundTripsMultilineSnippets() {
        val original = listOf("user@example.com", "123 Main St\nApt 4B")
        val encoded = PinnedSnippetsCodec.encode(original)
        assertEquals(original, PinnedSnippetsCodec.decode(encoded))
    }
}
