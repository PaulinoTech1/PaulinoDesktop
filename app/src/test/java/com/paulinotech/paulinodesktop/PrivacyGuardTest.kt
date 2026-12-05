package com.paulinotech.paulinodesktop

import android.app.Notification
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PrivacyGuardTest {
    @Test fun aSessionExtraWithoutThisProcessTokenIsIgnored() {
        assertFalse(SessionGate.matches(null))
        assertFalse(SessionGate.matches("notes"))
        assertFalse(SessionGate.matches("ab".repeat(16)))
    }

    @Test fun theTokenThisProcessIssuedMatches() {
        assertTrue(SessionGate.matches(SessionGate.tokenForTest()))
    }

    @Test fun codesAreRedactedAndOrdinaryWordsStay() {
        assertEquals("Your code is ••••", SensitiveText.redact("Your code is 4821"))
        assertEquals("Gmail ••••••", SensitiveText.redact("Gmail 123456"))
        assertEquals("Meeting at 3", SensitiveText.redact("Meeting at 3"))
    }

    @Test fun secretNotificationsKeepTheAppNameOnly() {
        assertEquals("Messages" to "", NotificationPreview.visible("Messages", "123456", "Your code is 4821", Notification.VISIBILITY_SECRET))
        assertEquals("Alice" to "", NotificationPreview.visible("Messages", "Alice", "be there at 6", Notification.VISIBILITY_PRIVATE))
        assertEquals("Alice" to "on my way", NotificationPreview.visible("Messages", "Alice", "on my way", Notification.VISIBILITY_PUBLIC))
    }

    @Test fun aSavedUsbCertificateIsNotReplaced() {
        val pin = "ab".repeat(32)
        val other = "cd".repeat(32)
        assertTrue(UsbKeyPolicy.canStore(existing = null, incoming = pin))
        assertTrue(UsbKeyPolicy.canStore(existing = pin, incoming = pin))
        assertFalse(UsbKeyPolicy.canStore(existing = pin, incoming = other))
        assertFalse(UsbKeyPolicy.canStore(existing = null, incoming = "nope"))
    }

    @Test fun anOpenPortWithoutACertificateIsNotTheComputer() {
        val cable = UsbCable(connected = true, configured = true, adb = true)
        val detail = UsbLink.detail(cable, UsbProbe.Result.OPEN, checking = false)
        assertTrue(detail.contains("not treated as the computer"))
        assertEquals("USB port open, certificate not saved", UsbLink.shellLine(cable, UsbProbe.Result.OPEN, checking = false))
        assertTrue(UsbLink.detail(cable, UsbProbe.Result.REACHABLE, checking = false).contains("saved certificate"))
    }
}
