package com.paulinotech.paulinodesktop

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SecondaryHomePolicyTest {
    @Test fun forwardsOnlyFromNonDefaultDisplayWhenNotMirroring() {
        assertTrue(SecondaryHomePolicy.shouldForwardToDesktop(displayId = 2, mirroring = false))
        assertFalse(SecondaryHomePolicy.shouldForwardToDesktop(displayId = 0, mirroring = false))
        assertFalse(SecondaryHomePolicy.shouldForwardToDesktop(displayId = 2, mirroring = true))
    }

    @Test fun statusLabelReflectsEnabledState() {
        assertEquals("External display home: On", SecondaryHomePolicy.statusLabel(true))
        assertEquals("Enable external display home", SecondaryHomePolicy.statusLabel(false))
    }
}
