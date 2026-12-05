package com.paulinotech.paulinodesktop.hardware

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Runs only while a hardware keyboard is attached to the phone. */
@RunWith(AndroidJUnit4::class)
class KeyboardHardwareTest {
    @Before fun setUp() {
        Desk.assumeHardwareKeyboard()
        Desk.launch()
    }

    @After fun tearDown() = Desk.backToDesktop()

    @Test fun theSearchFieldSaysTypeToSearch() {
        assertTrue(Desk.hasText("Type to search"))
        assertFalse(Desk.hasText("Search applications"))
    }

    @Test fun aLetterNarrowsTheCatalog() {
        val before = Desk.applicationCount()
        Desk.focusSearch()
        Desk.device().pressKeyCode(android.view.KeyEvent.KEYCODE_S)
        Desk.device().waitForIdle(800)
        val after = Desk.applicationCount()
        assertTrue("before=$before after=$after", after != null && before != null && after <= before)
    }

    @Test fun escapeOrDeleteCanClearAQuery() {
        Desk.focusSearch()
        Desk.device().pressKeyCode(android.view.KeyEvent.KEYCODE_Z)
        Desk.device().pressKeyCode(android.view.KeyEvent.KEYCODE_Z)
        Desk.device().waitForIdle(400)
        Desk.clearSearch()
        assertTrue(Desk.hasText("Type to search") || (Desk.applicationCount() ?: 0) > 0)
    }

    @Test fun theControlCenterStillOpensWithAKeyboardAttached() {
        Desk.openControlCenter()
        assertTrue(Desk.hasText("Commands"))
    }
}
