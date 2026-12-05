package com.paulinotech.paulinodesktop

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class UsbConfigTest {
    @Test fun manifestMatchesTheUsbConfiguration() {
        val manifest = manifestFile()
        val problems = UsbConfig.problems(UsbConfig.declarationFromManifest(manifest.readText()))
        assertEquals(emptyList<String>(), problems)
    }

    @Test fun commandsStayOnThePhoneBoxPortAndThisAuthority() {
        assertEquals("adb reverse tcp:8765 tcp:8765", UsbConfig.reverseCommand())
        assertEquals(
            "adb shell content query --uri content://com.paulinotech.paulinodesktop.usb/key",
            UsbConfig.queryCommand(),
        )
        assertTrue(UsbConfig.insertCommand("ab".repeat(32)).contains("content://com.paulinotech.paulinodesktop.usb/pin"))
        assertTrue(UsbConfig.summary().contains("adb reverse tcp:8765 tcp:8765"))
        assertEquals(3, UsbConfig.helpLines().size)
    }

    @Test fun aDriftedManifestIsRejected() {
        val declared = UsbDeclaration(
            authority = "com.example.usb",
            exported = false,
            readPermission = "android.permission.INTERNET",
            writePermission = "android.permission.INTERNET",
            providerName = ".Other",
            hasInternet = false,
        )
        val problems = UsbConfig.problems(declared)
        assertTrue(problems.any { it.contains("Authority") })
        assertTrue(problems.any { it.contains("not exported") })
        assertTrue(problems.any { it.contains("INTERNET is missing") })
    }

    @Test fun theDesktopStaysQuietUntilACableIsPluggedIn() {
        assertNull(UsbLink.shellLine(UsbCable(), null, checking = false))
        assertEquals("USB charging only", UsbLink.shellLine(UsbCable(connected = true), null, checking = false))
        val debugging = UsbCable(connected = true, configured = true, adb = true)
        assertEquals("USB checking tunnel on port 8765", UsbLink.shellLine(debugging, null, checking = true))
        assertEquals("USB tunnel on port 8765", UsbLink.shellLine(debugging, UsbProbe.Result.REACHABLE, checking = false))
        assertEquals("USB debugging, no tunnel", UsbLink.shellLine(debugging, UsbProbe.Result.REFUSED, checking = false))
    }

    private fun manifestFile(): File {
        val candidates = listOf(
            File("src/main/AndroidManifest.xml"),
            File("app/src/main/AndroidManifest.xml"),
        )
        return candidates.firstOrNull { it.isFile } ?: error("Manifest not found from ${File(".").absolutePath}")
    }
}
