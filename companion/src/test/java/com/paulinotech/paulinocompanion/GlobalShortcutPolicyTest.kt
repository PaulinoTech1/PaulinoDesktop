package com.paulinotech.paulinocompanion

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GlobalShortcutPolicyTest {
    @Test fun matchesAllSupportedGlobalHotkeysOnKeyDown() {
        assertEquals(
            GlobalDesktopAction.COMMAND_PALETTE,
            GlobalShortcutPolicy.match(GlobalShortcutPolicy.KEYCODE_SPACE, isCtrlPressed = true, isAltPressed = false, isMetaPressed = false, isKeyDown = true)
        )
        assertEquals(
            GlobalDesktopAction.APP_SWITCHER,
            GlobalShortcutPolicy.match(GlobalShortcutPolicy.KEYCODE_TAB, isCtrlPressed = false, isAltPressed = true, isMetaPressed = false, isKeyDown = true)
        )
        assertEquals(
            GlobalDesktopAction.FILES_WINDOW,
            GlobalShortcutPolicy.match(GlobalShortcutPolicy.KEYCODE_E, isCtrlPressed = false, isAltPressed = false, isMetaPressed = true, isKeyDown = true)
        )
        assertEquals(
            GlobalDesktopAction.NOTES_WINDOW,
            GlobalShortcutPolicy.match(GlobalShortcutPolicy.KEYCODE_N, isCtrlPressed = false, isAltPressed = false, isMetaPressed = true, isKeyDown = true)
        )
        assertEquals(
            GlobalDesktopAction.SHOW_DESKTOP,
            GlobalShortcutPolicy.match(GlobalShortcutPolicy.KEYCODE_D, isCtrlPressed = false, isAltPressed = false, isMetaPressed = true, isKeyDown = true)
        )
    }

    @Test fun ignoresKeyUpAndUnmodifiedKeys() {
        assertNull(GlobalShortcutPolicy.match(GlobalShortcutPolicy.KEYCODE_SPACE, isCtrlPressed = true, isAltPressed = false, isMetaPressed = false, isKeyDown = false))
        assertNull(GlobalShortcutPolicy.match(GlobalShortcutPolicy.KEYCODE_SPACE, isCtrlPressed = false, isAltPressed = false, isMetaPressed = false, isKeyDown = true))
    }

    @Test fun debouncesRapidRepeatTriggers() {
        assertFalse(GlobalShortcutPolicy.shouldTrigger(lastTriggeredMs = 1000L, nowMs = 1100L))
        assertTrue(GlobalShortcutPolicy.shouldTrigger(lastTriggeredMs = 1000L, nowMs = 1250L))
    }
}
