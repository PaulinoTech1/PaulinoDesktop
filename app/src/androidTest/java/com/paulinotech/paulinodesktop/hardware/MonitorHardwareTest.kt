package com.paulinotech.paulinodesktop.hardware

import android.os.Build
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Runs only while an external monitor with product info is connected. */
@RunWith(AndroidJUnit4::class)
class MonitorHardwareTest {
    @Before fun requireMonitor() = Desk.assumeMonitor()

    @Test fun theMonitorHasAProductName() {
        val monitor = Desk.monitors().first()
        val info = if (Build.VERSION.SDK_INT >= 31) monitor.deviceProductInfo else null
        assertNotNull(info)
        assertTrue(!info!!.name.isNullOrBlank())
    }

    @Test fun theMonitorIsNotTheBuiltInDisplay() {
        Desk.monitors().forEach { monitor ->
            assertTrue(monitor.displayId != 0)
        }
    }

    @Test fun theMonitorModeIsAtLeastHd() {
        val mode = Desk.monitors().first().mode
        assertTrue("width=${mode.physicalWidth}", mode.physicalWidth >= 1280)
        assertTrue("height=${mode.physicalHeight}", mode.physicalHeight >= 720)
    }

    @Test fun theMonitorRefreshIsAtLeastThirty() {
        assertTrue(Desk.monitors().first().mode.refreshRate >= 30f)
    }

    @Test fun theDesktopWindowExistsWhileTheMonitorIsAttached() {
        Desk.launch()
        val windows = Desk.shell("dumpsys window windows")
        assertTrue(windows.contains(Desk.PKG))
        Desk.backToDesktop()
    }

    @Test fun theControlCenterCanNameAnExternalMonitor() {
        Desk.launch()
        Desk.openControlCenter()
        assertTrue(
            Desk.hasText("External monitor") ||
                Desk.hasText("Phone screen") ||
                Desk.hasText("Mirroring")
        )
        Desk.backToDesktop()
    }
}
