package com.paulinotech.paulinodesktop.hardware

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** USB cable reporting and the certificate that adb is allowed to write once. */
@RunWith(AndroidJUnit4::class)
class UsbHardwareTest {
    @Before fun setUp() = Desk.launch()

    @After fun tearDown() {
        Desk.forgetTestCertificate()
        Desk.backToDesktop()
    }

    @Test fun anUnpluggedPhoneDoesNotClaimATunnel() {
        val usb = Desk.usb()
        org.junit.Assume.assumeTrue(
            "A USB cable is connected",
            !usb.connected && !usb.configured && !usb.hostConnected
        )
        Desk.openSettings()
        Desk.scrollUntil("No USB cable")
        assertTrue(Desk.hasTextContaining("No USB cable"))
        assertFalse(Desk.hasTextContaining("answered with the saved certificate"))
        assertFalse(Desk.hasText("USB tunnel on port 8765"))
    }

    @Test fun aChargeOnlyCableSaysThePortHasNoData() {
        val usb = Desk.usb()
        org.junit.Assume.assumeTrue("Cable is not charge-only", usb.connected && !usb.configured)
        Desk.openSettings()
        Desk.scrollUntil("only carries power")
        assertTrue(Desk.hasTextContaining("only carries power"))
    }

    @Test fun aDebuggingCableDoesNotTrustAnUnauthenticatedPort() {
        Desk.assumeUsbDebugging()
        Desk.openSettings()
        Desk.scrollUntil("USB")
        if (Desk.debuggable() && Desk.usbPrefs().contains("name=\"pin\"")) {
            assertTrue(Desk.hasTextContaining("certificate") || Desk.hasTextContaining("tunnel"))
        } else {
            assertFalse(Desk.hasTextContaining("answered with the saved certificate"))
        }
    }

    @Test fun theSettingsPageNamesTheReverseCommand() {
        Desk.openSettings()
        Desk.scrollUntil("content://com.paulinotech.paulinodesktop.usb/key")
        assertTrue(Desk.hasTextContaining("adb reverse tcp:8765 tcp:8765"))
        assertTrue(Desk.hasTextContaining("content://com.paulinotech.paulinodesktop.usb/key"))
    }

    @Test fun aFirstCertificateIsSavedAndASecondIsRejected() {
        Desk.assumeDebuggable()
        val first = "ab".repeat(32)
        val second = "cd".repeat(32)
        Desk.shell("content insert --uri content://com.paulinotech.paulinodesktop.usb/pin --bind fp:s:$first")
        Desk.shell("content insert --uri content://com.paulinotech.paulinodesktop.usb/pin --bind fp:s:$second")
        val saved = Desk.usbPrefs()
        assertTrue(saved.contains(first))
        assertFalse(saved.contains(second))
    }

    @Test fun settingsOffersToForgetASavedCertificate() {
        Desk.assumeDebuggable()
        Desk.shell("content insert --uri content://com.paulinotech.paulinodesktop.usb/pin --bind fp:s:${"ab".repeat(32)}")
        Desk.launch()
        Desk.openSettings()
        Desk.scrollUntil("Forget computer certificate")
        Desk.clickText("Forget computer certificate")
        val gone = Desk.device().wait(androidx.test.uiautomator.Until.gone(androidx.test.uiautomator.By.text("Forget computer certificate")), 5_000)
        assertTrue("Forget stayed on screen", gone)
        assertFalse(Desk.usbPrefs().contains("name=\"pin\""))
    }

    @Test fun aHostOnlyConnectionIsDescribedAsUsbHost() {
        val usb = Desk.usb()
        org.junit.Assume.assumeTrue("Phone is not a USB host", usb.hostConnected && !usb.connected && !usb.configured)
        Desk.openSettings()
        Desk.scrollUntil("USB")
        assertTrue(Desk.hasTextContaining("USB host"))
    }

    @Test fun forgettingIsHiddenWhenNoCertificateIsSaved() {
        Desk.assumeDebuggable()
        org.junit.Assume.assumeTrue("A certificate is already saved", !Desk.usbPrefs().contains("name=\"pin\""))
        Desk.openSettings()
        Desk.scrollUntil("USB")
        assertFalse(Desk.hasText("Forget computer certificate"))
    }
}
