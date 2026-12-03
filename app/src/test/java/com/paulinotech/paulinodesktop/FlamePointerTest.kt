package com.paulinotech.paulinodesktop

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FlamePointerTest {
    @Test fun theHotspotIsTheArrowTipNotTheFlames() {
        assertEquals(11f, FlamePointerSpec.HOTSPOT_X)
        assertEquals(7f, FlamePointerSpec.HOTSPOT_Y)
        // The tip is in the top-left of the 128px artwork; flames start further right.
        assertTrue(FlamePointerSpec.HOTSPOT_X < FlamePointerSpec.DESIGN_PX * 0.15f)
        assertTrue(FlamePointerSpec.HOTSPOT_Y < FlamePointerSpec.DESIGN_PX * 0.15f)
        assertTrue(FlamePointerSpec.FLAME_MIN_X > FlamePointerSpec.HOTSPOT_X + 40f)
    }

    @Test fun thePointerScalesFromAFixedDesignSize() {
        assertEquals(32, FlamePointerSpec.SIZE_DP)
        assertEquals(128, FlamePointerSpec.DESIGN_PX)
        assertEquals(11f, FlamePointer.hotspotX(128))
        assertEquals(7f, FlamePointer.hotspotY(128))
        // 32dp at the monitor's 150dpi (density 150/160) is 30px.
        assertEquals(11f * 30 / 128, FlamePointer.hotspotX(30), 0.01f)
        assertEquals(7f * 30 / 128, FlamePointer.hotspotY(30), 0.01f)
    }

    @Test fun theFlamesStayBlackWithALightEdge() {
        // Pure black would vanish on the dark wallpaper; the fill is still read as black.
        assertEquals(0xFF0C0C0C.toInt(), FlamePointerSpec.FLAME_FILL)
        val edge = FlamePointerSpec.FLAME_EDGE
        val r = (edge shr 16) and 0xFF
        val g = (edge shr 8) and 0xFF
        val b = edge and 0xFF
        assertTrue(r > 200 && g > 200 && b > 180)
        // The arrow stays a light, usable pointer.
        assertEquals(0xFFF8F8F8.toInt(), FlamePointerSpec.ARROW_FILL)
    }
}
