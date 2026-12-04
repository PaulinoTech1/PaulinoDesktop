package com.paulinotech.paulinodesktop

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SetupGuideTest {
    @Test fun reportsProgressAcrossSetups() {
        val empty = LaptopSetupStatus(
            hardwareKeyboard = false,
            onMonitor = false,
            screenMirroring = false,
            hasFolder = false,
            webShortcutCount = 0,
            populatedWorkspaceCount = 0
        )
        assertEquals(0, empty.completedSteps)
        assertEquals("0 of 5 ready", empty.progressLabel())
        assertFalse(empty.allDone)

        val mirroring = empty.copy(hardwareKeyboard = true, screenMirroring = true, hasFolder = true)
        assertTrue(mirroring.displayReady)
        assertEquals(3, mirroring.completedSteps)
        assertEquals("Screen mirroring mode is on", mirroring.displayHeadline())

        val done = mirroring.copy(onMonitor = true, webShortcutCount = 4, populatedWorkspaceCount = 1)
        assertTrue(done.allDone)
        assertEquals("5 of 5 ready", done.progressLabel())
        assertEquals("External monitor connected", done.displayHeadline())
    }
}
