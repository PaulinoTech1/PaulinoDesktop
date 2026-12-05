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

    @Test fun setupCardSaysWhenNoMonitorIsConnected() {
        val phone = ShellMode.setupCardDetail(onMonitor = false)
        assertTrue(phone.contains("No monitor connected"))
        assertTrue(phone.contains("screen mirroring"))
        val monitor = ShellMode.setupCardDetail(onMonitor = true)
        assertFalse(monitor.contains("No monitor connected"))
        assertTrue(monitor.contains("keyboard"))
    }

    @Test fun dockPinHintIsOnlyOnTheWideEmptyDock() {
        assertTrue(ShellMode.showDockPinHint(pinnedEmpty = true, compact = false))
        assertFalse(ShellMode.showDockPinHint(pinnedEmpty = true, compact = true))
        assertFalse(ShellMode.showDockPinHint(pinnedEmpty = false, compact = false))
        assertEquals("Pin apps from Apps", ShellMode.dockPinHint())
        assertEquals("Open Apps and pin the ones you want on the taskbar.", ShellMode.emptyDockTip())
    }

    @Test fun folderOverflowMentionsOnlyWhatIsHidden() {
        assertEquals(null, ShellMode.folderOverflow(visible = 3, listed = 3, truncated = false))
        assertEquals("9 more in this folder. Open the folder to see the rest.", ShellMode.folderOverflow(visible = 12, listed = 21, truncated = false))
        assertEquals("The folder may have more files. Open the folder to see the rest.", ShellMode.folderOverflow(visible = 12, listed = 12, truncated = true))
        assertEquals("36 more listed, and the folder may still have more. Open the folder to see the rest.", ShellMode.folderOverflow(visible = 12, listed = 48, truncated = true))
    }

    @Test fun keyboardShortcutListCoversTheRealShortcuts() {
        val keys = ShellMode.keyboardShortcutLines().map { it.first }
        assertTrue(keys.contains("Ctrl+Space"))
        assertTrue(keys.contains("Ctrl+E"))
        assertTrue(keys.contains("Ctrl+N"))
        assertTrue(keys.contains("Ctrl+Shift+V"))
        assertTrue(keys.contains("Ctrl+F"))
        assertTrue(keys.contains("Ctrl+,"))
        assertTrue(keys.contains("F1 or Ctrl+/"))
        assertTrue(keys.contains("Ctrl+Shift+W"))
        assertTrue(keys.contains("Ctrl+1, Ctrl+2, or Ctrl+3"))
        assertTrue(keys.contains("Esc"))
        assertTrue(keys.contains("Ctrl+Tab"))
        assertTrue(keys.contains("Shift+Enter"))
        assertEquals(14, keys.size)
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
