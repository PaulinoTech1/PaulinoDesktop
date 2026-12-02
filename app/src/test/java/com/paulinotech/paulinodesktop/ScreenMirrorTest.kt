package com.paulinotech.paulinodesktop

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreenMirrorTest {
    @Test fun wideWindowsKeepTheDesktopWithoutMirroring() {
        assertTrue(ScreenMirror.useDesktopLayout(1000f, 600f, mirroring = false))
        assertFalse(ScreenMirror.useDesktopLayout(700f, 360f, mirroring = false))
    }

    @Test fun mirroringAcceptsALandscapeWindowFrom600dp() {
        assertTrue(ScreenMirror.useDesktopLayout(800f, 360f, mirroring = true))
        assertTrue(ScreenMirror.useDesktopLayout(600f, 360f, mirroring = true))
        assertFalse(ScreenMirror.useDesktopLayout(599f, 360f, mirroring = true))
    }

    @Test fun mirroringDoesNotForceThePortraitDesktop() {
        assertFalse(ScreenMirror.useDesktopLayout(412f, 900f, mirroring = true))
        assertFalse(ScreenMirror.useDesktopLayout(640f, 700f, mirroring = true))
    }

    @Test fun shortChromeOnlyWhileMirroring() {
        assertTrue(ScreenMirror.shortChrome(360f, mirroring = true))
        assertFalse(ScreenMirror.shortChrome(360f, mirroring = false))
        assertFalse(ScreenMirror.shortChrome(900f, mirroring = true))
    }

    @Test fun statusLineAppearsOnlyWhileMirroring() {
        assertNull(ScreenMirror.statusLine(false))
        assertEquals("Screen mirroring: apps open full screen on the mirrored screen.", ScreenMirror.statusLine(true))
    }

    @Test fun mirroringIgnoresExternalDisplays() {
        assertEquals(0, DisplayTarget.choose(0, 3, setOf(0, 3), mirroring = true))
        assertEquals(3, DisplayTarget.choose(0, 3, setOf(0, 3), mirroring = false))
        assertEquals(3, DisplayTarget.choose(0, 3, setOf(0, 3)))
    }

    @Test fun clockTicksAtTheNextMinute() {
        assertEquals(60_000L, Ticker.millisToNextMinute(0L))
        assertEquals(1_000L, Ticker.millisToNextMinute(59_000L))
        assertEquals(30_000L, Ticker.millisToNextMinute(90_000L))
    }
}