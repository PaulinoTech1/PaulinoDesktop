package com.paulinotech.paulinocompanion

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TouchpadEngineTest {
    @Test fun clampsPointerWithinExternalMonitorBounds() {
        val start = TouchpadEngine.centerOf(1920, 1080)
        assertEquals(960f, start.x, 0.01f)
        assertEquals(540f, start.y, 0.01f)

        val farRight = TouchpadEngine.applyDelta(start, dx = 5000f, dy = 5000f, sensitivity = 2f, displayWidth = 1920, displayHeight = 1080)
        assertEquals(1919f, farRight.x, 0.01f)
        assertEquals(1079f, farRight.y, 0.01f)

        val topLeft = TouchpadEngine.applyDelta(start, dx = -5000f, dy = -5000f, sensitivity = 2f, displayWidth = 1920, displayHeight = 1080)
        assertEquals(0f, topLeft.x, 0.01f)
        assertEquals(0f, topLeft.y, 0.01f)
    }

    @Test fun distinguishesQuickTapFromDrag() {
        assertTrue(TouchpadEngine.isTap(totalDistancePx = 5f, durationMs = 90L))
        assertFalse(TouchpadEngine.isTap(totalDistancePx = 40f, durationMs = 90L))
        assertFalse(TouchpadEngine.isTap(totalDistancePx = 4f, durationMs = 400L))
    }

    @Test fun scrollGestureStaysInsideDisplayMargins() {
        val vector = TouchpadEngine.scrollGesture(PointerPoint(500f, 500f), deltaY = 120f, displayWidth = 1920, displayHeight = 1080)
        assertEquals(500f, vector.startX, 0.01f)
        assertEquals(500f, vector.endX, 0.01f)
        assertTrue(vector.endY > vector.startY)
        assertTrue(vector.endY <= 1072f)
    }
}
