package com.paulinotech.paulinodesktop

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UsbLinkTest {
    @Test fun reportUsesThePhoneBoxFlagWords() {
        assertEquals("", UsbLink.report(UsbCable()))
        assertEquals(
            "connected,configured,adb",
            UsbLink.report(UsbCable(connected = true, configured = true, adb = true)),
        )
        assertEquals("host", UsbLink.report(UsbCable(hostConnected = true)))
    }

    @Test fun headlineSeparatesChargeOnlyDataAndDebugging() {
        assertEquals("No USB cable", UsbLink.headline(UsbCable()))
        assertEquals("USB host", UsbLink.headline(UsbCable(hostConnected = true)))
        assertEquals("Charging only", UsbLink.headline(UsbCable(connected = true)))
        assertEquals("USB data", UsbLink.headline(UsbCable(connected = true, configured = true)))
        assertEquals("USB data with debugging", UsbLink.headline(UsbCable(connected = true, configured = true, adb = true)))
    }

    @Test fun detailExplainsTheCableBeforeItTalksAboutTheTunnel() {
        val charge = UsbCable(connected = true)
        assertTrue(UsbLink.detail(charge, null, checking = false).contains("only carries power"))
        val data = UsbCable(connected = true, configured = true)
        assertTrue(UsbLink.detail(data, null, checking = false).contains("USB debugging is off"))
        val host = UsbCable(hostConnected = true)
        assertTrue(UsbLink.detail(host, null, checking = false).contains("USB host"))
        assertEquals("No USB cable is connected.", UsbLink.detail(UsbCable(), null, checking = false))
    }

    @Test fun debuggingProbesAndThenReportsTheTunnel() {
        val cable = UsbCable(connected = true, configured = true, adb = true)
        assertTrue(UsbLink.worthProbing(cable))
        assertFalse(UsbLink.worthProbing(UsbCable(connected = true, configured = true)))
        assertTrue(UsbLink.detail(cable, null, checking = true).contains("Checking"))
        assertTrue(UsbLink.detail(cable, UsbProbe.Result.REFUSED, checking = false).contains("No computer is listening"))
        assertTrue(UsbLink.detail(cable, UsbProbe.Result.STALLED, checking = false).contains("stayed silent"))
        assertTrue(UsbLink.detail(cable, UsbProbe.Result.REACHABLE, checking = false).contains("answered"))
    }

    @Test fun aWorkingTunnelIsTrustedAndAStalledOneIsSkipped() {
        var now = 1_000L
        val health = UsbHealth(okForMs = 10_000, downForMs = 15_000, clock = { now })
        assertNull(health.decide())
        health.ok()
        assertEquals(true, health.decide())
        now += 10_000
        assertNull(health.decide())
        health.down()
        assertEquals(false, health.decide())
        now += 14_999
        assertEquals(false, health.decide())
        now += 1
        assertNull(health.decide())
        health.ok()
        health.unsure()
        assertNull(health.decide())
    }

    @Test fun pinIs64LowercaseHexAndTheKeyIs32Bytes() {
        assertTrue(UsbKeyPolicy.isPin("ab".repeat(32)))
        assertFalse(UsbKeyPolicy.isPin("AB".repeat(32)))
        assertFalse(UsbKeyPolicy.isPin("ab".repeat(31)))
        val key = UsbKeyPolicy.generate(ByteArray(32))
        assertEquals("A".repeat(43), key)
        assertEquals(
            "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
            UsbPins.sha256(ByteArray(0)),
        )
    }
}
