package com.paulinotech.paulinodesktop

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WindowedLaunchTest {
    @Test fun onlyBoundedSameProfileLaunchesUseTheDesktopActivity() {
        assertTrue(WindowedLaunch.viaDesktopActivity(hasBounds = true, sameProfile = true))
        assertFalse(WindowedLaunch.viaDesktopActivity(hasBounds = false, sameProfile = true))
        assertFalse(WindowedLaunch.viaDesktopActivity(hasBounds = true, sameProfile = false))
    }

    @Test fun windowIsTheDefaultOnTheMonitor() {
        assertTrue(WindowedLaunch.wantsWindow(fullscreen = false, targetExternal = true, mirroring = false))
    }

    @Test fun fullscreenChoiceNeverRequestsAWindow() {
        assertFalse(WindowedLaunch.wantsWindow(fullscreen = true, targetExternal = true, mirroring = false))
    }

    @Test fun phoneAndMirroringKeepTodaysLaunch() {
        assertFalse(WindowedLaunch.wantsWindow(fullscreen = false, targetExternal = false, mirroring = false))
        assertFalse(WindowedLaunch.wantsWindow(fullscreen = false, targetExternal = true, mirroring = true))
    }

    @Test fun fullscreenNoteOnlyWhenTheDesktopIsFullScreenAndOnce() {
        assertTrue(WindowedLaunch.showFullscreenNote(requestedWindow = true, desktopInWindow = false, alreadyShown = false))
        assertFalse(WindowedLaunch.showFullscreenNote(requestedWindow = true, desktopInWindow = false, alreadyShown = true))
        assertFalse(WindowedLaunch.showFullscreenNote(requestedWindow = true, desktopInWindow = true, alreadyShown = false))
        assertFalse(WindowedLaunch.showFullscreenNote(requestedWindow = false, desktopInWindow = false, alreadyShown = false))
    }

    @Test fun centeredWindowLeavesTheDesktopVisibleAround() {
        val tile = WindowLayout.centered(0, 0, 1920, 1080)
        assertTrue(tile.left > 0 && tile.top > 0 && tile.right < 1920 && tile.bottom < 1080)
    }

    @Test fun notesDoNotPromiseAWindow() {
        assertTrue(WindowedLaunch.fullscreenNote("Maps").contains("may have opened full screen"))
        assertTrue(WindowedLaunch.WORKSPACE_NOTE.contains("may not apply"))
    }
}
