package com.paulinotech.paulinodesktop

import org.junit.Assert.assertEquals
import org.junit.Test

class DesktopWindowsTest {
    @Test fun touchpadAlwaysTargetsPhoneDisplayZero() {
        assertEquals(0, DesktopWindowsPolicy.targetDisplayFor(ToolWindowKind.TOUCHPAD_COMPANION, desktopDisplayId = 3, connectedMonitorId = 3, mirroring = false))
        assertEquals(0, DesktopWindowsPolicy.targetDisplayFor(ToolWindowKind.TOUCHPAD_COMPANION, desktopDisplayId = 0, connectedMonitorId = 4, mirroring = true))
    }

    @Test fun notesAndFilesTargetConnectedMonitorUnlessMirroring() {
        assertEquals(3, DesktopWindowsPolicy.targetDisplayFor(ToolWindowKind.NOTES, desktopDisplayId = 0, connectedMonitorId = 3, mirroring = false))
        assertEquals(3, DesktopWindowsPolicy.targetDisplayFor(ToolWindowKind.FILES, desktopDisplayId = 3, connectedMonitorId = 3, mirroring = false))
        assertEquals(0, DesktopWindowsPolicy.targetDisplayFor(ToolWindowKind.NOTES, desktopDisplayId = 0, connectedMonitorId = 3, mirroring = true))
        assertEquals(0, DesktopWindowsPolicy.targetDisplayFor(ToolWindowKind.FILES, desktopDisplayId = 0, connectedMonitorId = null, mirroring = false))
    }

    @Test fun defaultSnapsTileFilesLeftAndNotesRight() {
        assertEquals(WindowSnap.LEFT_HALF, DesktopWindowsPolicy.defaultSnapFor(ToolWindowKind.FILES))
        assertEquals(WindowSnap.RIGHT_HALF, DesktopWindowsPolicy.defaultSnapFor(ToolWindowKind.NOTES))
        assertEquals(WindowSnap.FULLSCREEN, DesktopWindowsPolicy.defaultSnapFor(ToolWindowKind.TOUCHPAD_COMPANION))
    }
}
