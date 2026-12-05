package com.paulinotech.paulinodesktop.hardware

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Opens the desk surfaces from the control menu and checks they come back with Back. */
@RunWith(AndroidJUnit4::class)
class DeskSurfaceHardwareTest {
    @Before fun setUp() = Desk.launch()

    @After fun tearDown() = Desk.backToDesktop()

    @Test fun settingsOpensOnAppearance() {
        Desk.openSettings()
        assertTrue(Desk.hasText("Theme"))
        assertTrue(Desk.hasText("Dark") || Desk.hasText("Light") || Desk.hasText("System"))
        assertTrue(Desk.hasText("Laptop setup guide"))
    }

    @Test fun settingsReachesTheUsbSection() {
        Desk.openSettings()
        val usb = Desk.usb()
        val marker = when {
            !usb.connected && !usb.configured && !usb.hostConnected -> "No USB cable"
            usb.connected && !usb.configured -> "only carries power"
            else -> "USB"
        }
        Desk.scrollUntil(marker)
        when {
            !usb.connected && !usb.configured && !usb.hostConnected -> assertTrue(Desk.hasTextContaining("No USB cable"))
            usb.connected && !usb.configured -> assertTrue(Desk.hasTextContaining("only carries power"))
            usb.adb -> assertTrue(Desk.hasTextContaining("USB debugging") || Desk.hasTextContaining("certificate") || Desk.hasTextContaining("tunnel"))
            else -> assertTrue(Desk.hasTextContaining("USB"))
        }
    }

    @Test fun settingsReachesFilesAndNotifications() {
        Desk.openSettings()
        Desk.scrollUntil("No folder chosen.")
        assertTrue(Desk.hasTextContaining("folder") || Desk.hasText("Choose a folder"))
        Desk.scrollUntil("one-time codes")
        assertTrue(Desk.hasTextContaining("one-time codes"))
    }

    @Test fun settingsBackReturnsToTheCatalog() {
        Desk.openSettings()
        Desk.device().pressBack()
        assertTrue(Desk.hasText("Search applications") || Desk.hasText("Type to search"))
        assertFalse(Desk.hasText("Appearance"))
    }

    @Test fun filesOpens() {
        Desk.openControlCenter()
        Desk.clickText("Files")
        assertTrue(
            Desk.hasText("No folder connected yet.") ||
                Desk.hasText("Choose a folder") ||
                Desk.hasText("+ Add folder")
        )
    }

    @Test fun filesBackReturnsToTheCatalog() {
        Desk.openControlCenter()
        Desk.clickText("Files")
        Desk.waitText("Files")
        Desk.device().pressBack()
        assertTrue(Desk.hasText("Search applications") || Desk.hasText("Type to search"))
    }

    @Test fun notesOpensTheScratchpad() {
        Desk.openControlCenter()
        Desk.clickText("Notes")
        Desk.waitText("Offline scratchpad")
        assertTrue(Desk.hasText("New note") || Desk.hasText("Notes"))
    }

    @Test fun notesBackReturnsToTheCatalog() {
        Desk.openControlCenter()
        Desk.clickText("Notes")
        Desk.waitText("Offline scratchpad")
        Desk.device().pressBack()
        assertFalse(Desk.hasText("Offline scratchpad"))
    }

    @Test fun commandsOpensThePalette() {
        Desk.openControlCenter()
        Desk.clickText("Commands")
        Desk.waitText("Command palette")
        assertTrue(Desk.hasTextContaining("Apps, files, web apps"))
    }

    @Test fun thePaletteListsOpenFiles() {
        Desk.openControlCenter()
        Desk.clickText("Commands")
        Desk.waitText("Command palette")
        assertTrue(Desk.hasText("Open files") || Desk.hasTextContaining("Open files"))
    }

    @Test fun helpOpensTheShortcutSheet() {
        Desk.openControlCenter()
        Desk.clickText("Help (F1)")
        Desk.waitText("Help & shortcuts")
        assertTrue(Desk.hasTextContaining("Ctrl+Space") || Desk.hasTextContaining("USB"))
    }

    @Test fun setupGuideOpensFromTheMenu() {
        Desk.openControlCenter()
        Desk.clickText("Setup guide")
        Desk.waitText("Laptop setup guide")
        assertTrue(Desk.hasTextContaining("keyboard"))
    }

    @Test fun setupGuideIncludesTheUsbStep() {
        Desk.openControlCenter()
        Desk.clickText("Setup guide")
        Desk.waitText("Laptop setup guide")
        Desk.scrollUntil("USB to a computer")
        val usb = Desk.usb()
        if (!usb.connected && !usb.configured) assertTrue(Desk.hasTextContaining("No USB cable") || Desk.hasTextContaining("USB"))
    }

    @Test fun clipboardOpens() {
        Desk.openControlCenter()
        Desk.clickText("Clipboard")
        Desk.waitText("Clipboard & Snippets")
    }

    @Test fun workspacesOpens() {
        Desk.openControlCenter()
        Desk.clickText("Workspaces")
        assertTrue(Desk.hasTextContaining("Workspace") || Desk.hasTextContaining("Security") || Desk.hasTextContaining("Create"))
    }
}
