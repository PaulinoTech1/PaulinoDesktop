package com.paulinotech.paulinodesktop.hardware

import android.content.pm.ActivityInfo
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import android.view.Display
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Facts about the phone the suite is running on. These do not require a monitor or a USB cable. */
@RunWith(AndroidJUnit4::class)
class EnvironmentHardwareTest {
    @Test fun theScreenIsOnAndHasASize() {
        val device = Desk.device()
        assertTrue(device.displayWidth >= 720)
        assertTrue(device.displayHeight >= 1280)
    }

    @Test fun densityIsInAPhoneRange() {
        val density = Desk.target().resources.displayMetrics.densityDpi
        assertTrue("density=$density", density in 120..640)
    }

    @Test fun theBuiltInDisplayIsDisplayZero() {
        assertEquals(0, Display.DEFAULT_DISPLAY)
        val manager = Desk.target().getSystemService(android.hardware.display.DisplayManager::class.java)
        assertNotNull(manager)
        assertTrue(manager!!.displays.any { it.displayId == Display.DEFAULT_DISPLAY })
    }

    @Test fun everyDisplayReportsAPositiveMode() {
        val manager = Desk.target().getSystemService(android.hardware.display.DisplayManager::class.java)!!
        manager.displays.forEach { display ->
            val mode = display.mode
            assertTrue("${display.displayId} width", mode.physicalWidth > 0)
            assertTrue("${display.displayId} height", mode.physicalHeight > 0)
            assertTrue("${display.displayId} refresh", mode.refreshRate > 0f)
        }
    }

    @Test fun usbStickyBroadcastIsReadable() {
        val usb = Desk.usb()
        if (usb.configured) assertTrue("configured without a connection or host", usb.connected || usb.hostConnected || usb.adb)
        if (!usb.connected && !usb.configured && !usb.hostConnected) {
            assertFalse(usb.adb && usb.configured)
        }
    }

    @Test fun theLauncherActivityIsExported() {
        val activity = Desk.activity("MainActivity")
        if (Build.VERSION.SDK_INT >= 31) assertTrue(activity.exported)
        assertEquals(0, activity.flags and ActivityInfo.FLAG_EXCLUDE_FROM_RECENTS)
    }

    @Test fun theSessionEntryActivityRequiresTheDesktopSignature() {
        val activity = Desk.activity("SessionEntryActivity")
        if (Build.VERSION.SDK_INT >= 31) assertTrue(activity.exported)
        assertEquals("com.paulinotech.paulinodesktop.SESSION", activity.permission)
        assertTrue((activity.flags and ActivityInfo.FLAG_EXCLUDE_FROM_RECENTS) != 0)
    }

    @Test fun theSessionReceiverIsNotExported() {
        val receiver = Desk.target().packageManager.getReceiverInfo(Desk.component("SessionActionReceiver"), 0)
        if (Build.VERSION.SDK_INT >= 31) assertFalse(receiver.exported)
    }

    @Test fun theUsbProviderRequiresDump() {
        val provider = Desk.target().packageManager.resolveContentProvider("$PKG_USB", 0)
        assertNotNull(provider)
        assertEquals("android.permission.DUMP", provider!!.readPermission)
        assertEquals("android.permission.DUMP", provider.writePermission)
        if (Build.VERSION.SDK_INT >= 31) assertTrue(provider.exported)
    }

    @Test fun theNotificationListenerIsBoundByTheSystem() {
        val service = Desk.target().packageManager.getServiceInfo(
            Desk.component("DesktopNotificationListener"),
            PackageManager.GET_META_DATA
        )
        assertEquals("android.permission.BIND_NOTIFICATION_LISTENER_SERVICE", service.permission)
    }

    @Test fun cloudBackupIsOff() {
        val flags = Desk.target().applicationInfo.flags
        assertEquals(0, flags and ApplicationInfo.FLAG_ALLOW_BACKUP)
    }

    @Test fun theAppDoesNotRequestEveryPackage() {
        val requested = Desk.target().packageManager.getPackageInfo(Desk.PKG, PackageManager.GET_PERMISSIONS)
            .requestedPermissions.orEmpty()
        assertFalse(requested.contains("android.permission.QUERY_ALL_PACKAGES"))
    }

    @Test fun internetIsDeclaredForTheTunnelProbe() {
        val requested = Desk.target().packageManager.getPackageInfo(Desk.PKG, PackageManager.GET_PERMISSIONS)
            .requestedPermissions.orEmpty()
        assertTrue(requested.contains("android.permission.INTERNET"))
    }

    @Test fun theProcessIsTheDesktopPackage() {
        assertEquals(Desk.PKG, Desk.target().packageName)
    }

    private companion object {
        const val PKG_USB = "com.paulinotech.paulinodesktop.usb"
    }
}
