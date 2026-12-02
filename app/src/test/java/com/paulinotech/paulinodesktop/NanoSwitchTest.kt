package com.paulinotech.paulinodesktop

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NanoSwitchTest {
    @Test fun offNeverPreparesTheModel() {
        assertFalse(NanoSwitch.mayPrepare(false))
        assertFalse(NanoSwitch.mayPrepareOnResume(false, ready = false))
        assertFalse(NanoSwitch.mayPrepareOnResume(false, ready = true))
    }

    @Test fun onPreparesUntilReady() {
        assertTrue(NanoSwitch.mayPrepare(true))
        assertTrue(NanoSwitch.mayPrepareOnResume(true, ready = false))
        assertFalse(NanoSwitch.mayPrepareOnResume(true, ready = true))
    }

    @Test fun offNeverAsksEvenForASentenceOrAMiss() {
        assertFalse(NanoSwitch.mayAsk(false, true, "open my development workspace", 0))
        assertFalse(NanoSwitch.mayAsk(false, true, "photos", 0))
    }

    @Test fun onAsksOnlyWhenReadyAndTheGateAllows() {
        assertTrue(NanoSwitch.mayAsk(true, true, "photos", 0))
        assertFalse(NanoSwitch.mayAsk(true, false, "photos", 0))
        assertFalse(NanoSwitch.mayAsk(true, true, "chrome", 1))
    }

    @Test fun suggestionsNeedTheSwitchAndAReadyModel() {
        assertFalse(NanoSwitch.maySuggest(false, true))
        assertFalse(NanoSwitch.maySuggest(true, false))
        assertTrue(NanoSwitch.maySuggest(true, true))
    }

    @Test fun statusTextIsHiddenWhenOff() {
        assertNull(NanoSwitch.text(false, "Checking Gemini Nano…"))
        assertEquals("Checking Gemini Nano…", NanoSwitch.text(true, "Checking Gemini Nano…"))
        assertNull(NanoSwitch.text(true, null))
    }
}