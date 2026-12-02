package com.paulinotech.paulinodesktop

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionToolsTest {
    @Test fun rememberedExternalDisplayWinsWhenItIsConnected() {
        assertEquals(3, DisplayTarget.choose(activityDisplayId = 0, remembered = 3, connected = setOf(0, 3)))
    }

    @Test fun missingMonitorFallsBackToTheActivityDisplay() {
        assertEquals(0, DisplayTarget.choose(activityDisplayId = 0, remembered = 3, connected = setOf(0)))
    }

    @Test fun clipboardKeepsTheNewestFourAndDropsDuplicates() {
        val buffer = ClipBuffer()
        repeat(9) { buffer.add("clip $it") }
        buffer.add("clip 6")
        val saved = buffer.snapshot()
        assertEquals(ResourceBudget.CLIP_LIMIT, saved.size)
        assertEquals("clip 6", saved.first())
        assertEquals("clip 8", saved[1])
        assertEquals(listOf("clip 6", "clip 8", "clip 7", "clip 5"), saved)
    }

    @Test fun oneWindowIsCenteredInsideTheDisplay() {
        val tile = WindowLayout.centered(0, 0, 1920, 1080)
        assertEquals((1920 * 0.72f).toInt(), tile.right - tile.left)
        assertEquals((1080 * 0.72f).toInt(), tile.bottom - tile.top)
        assertTrue(kotlin.math.abs((tile.left + tile.right) / 2 - 960) <= 1)
        assertTrue(kotlin.math.abs((tile.top + tile.bottom) / 2 - 540) <= 1)
        assertTrue(tile.left > 0 && tile.top > 0 && tile.right < 1920 && tile.bottom < 1080)
    }
}
