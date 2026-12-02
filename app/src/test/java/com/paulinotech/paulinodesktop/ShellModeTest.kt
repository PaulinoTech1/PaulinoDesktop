package com.paulinotech.paulinodesktop

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShellModeTest {
    @Test fun wideIdleScreenIsTheDesktop() {
        assertTrue(ShellMode.showDesktop(wide = true, overviewOpen = false, query = ""))
    }

    @Test fun searchOrActivitiesLeavesTheDesktop() {
        assertFalse(ShellMode.showDesktop(wide = true, overviewOpen = true, query = ""))
        assertFalse(ShellMode.showDesktop(wide = true, overviewOpen = false, query = "f"))
        assertFalse(ShellMode.showDesktop(wide = true, overviewOpen = false, query = " "))
    }

    @Test fun taskbarKeepsPinsAndAddsOnlyUnpinnedRecents() {
        assertEquals(listOf("files"), ShellMode.taskbarRecent(listOf("settings", "chrome"), listOf("chrome", "files", "files")))
    }

    @Test fun narrowWindowKeepsTheCatalog() {
        assertFalse(ShellMode.showDesktop(wide = false, overviewOpen = false, query = ""))
    }

    @Test fun defaultWorkspacesKeepTheirKeys() {
        val profiles = WorkspaceCodec.defaults
        val slots = listOf<String?>(null, null, null)
        assertEquals("Ctrl+1", ShellMode.shortcutLabel("security", slots, profiles))
        assertEquals("Ctrl+2", ShellMode.shortcutLabel("development", slots, profiles))
        assertEquals("Ctrl+3", ShellMode.shortcutLabel("productivity", slots, profiles))
        assertEquals(null, ShellMode.shortcutLabel("custom", slots, profiles))
    }

    @Test fun explicitSlotReplacesThatDefault() {
        val profiles = WorkspaceCodec.defaults
        val slots = listOf<String?>("development", null, null)
        assertEquals("Ctrl+1, Ctrl+2", ShellMode.shortcutLabel("development", slots, profiles))
        assertEquals(null, ShellMode.shortcutLabel("security", slots, profiles))
    }
}
