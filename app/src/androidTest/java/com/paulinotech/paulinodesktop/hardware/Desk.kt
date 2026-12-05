package com.paulinotech.paulinodesktop.hardware

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.PersistableBundle
import android.view.Display
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue

/**
 * Drives the installed Paulino Desktop on a real phone.
 *
 * Run when the Pixel is connected:
 * `hardware-tests/Run-HardwareTests.ps1`
 *
 * Tests that need an external monitor, a USB data cable, or a hardware keyboard call [assumeMonitor],
 * [assumeUsbData], or [assumeHardwareKeyboard] and are skipped when that hardware is absent.
 */
internal object Desk {
    const val PKG = "com.paulinotech.paulinodesktop"
    const val USB_ACTION = "android.hardware.usb.action.USB_STATE"
    private const val TIMEOUT = 15_000L

    fun device(): UiDevice = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())

    fun target(): Context = InstrumentationRegistry.getInstrumentation().targetContext

    fun shell(command: String): String = device().executeShellCommand(command).orEmpty()

    fun debuggable(): Boolean =
        (target().applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0

    fun usb(): UsbSnapshot {
        val sticky = target().registerReceiver(null, IntentFilter(USB_ACTION))
        return UsbSnapshot(
            connected = sticky?.getBooleanExtra("connected", false) == true,
            configured = sticky?.getBooleanExtra("configured", false) == true,
            adb = sticky?.getBooleanExtra("adb", false) == true,
            hostConnected = sticky?.getBooleanExtra("host_connected", false) == true
        )
    }

    fun monitors(): List<Display> {
        val manager = target().getSystemService(DisplayManager::class.java) ?: return emptyList()
        return manager.displays.filter { display ->
            display.displayId != Display.DEFAULT_DISPLAY &&
                Build.VERSION.SDK_INT >= 31 &&
                display.deviceProductInfo != null
        }
    }

    fun hardwareKeyboard(): Boolean =
        target().resources.configuration.keyboard != Configuration.KEYBOARD_NOKEYS

    fun assumeMonitor() = assumeTrue("No external monitor is connected", monitors().isNotEmpty())

    fun assumeUsbData() = assumeTrue("No USB data cable is configured", usb().configured)

    fun assumeUsbDebugging() = assumeTrue("USB debugging is not reported on the cable", usb().adb && (usb().connected || usb().configured))

    fun assumeHardwareKeyboard() = assumeTrue("No hardware keyboard is attached", hardwareKeyboard())

    fun assumeDebuggable() = assumeTrue("Release builds cannot be inspected with run-as", debuggable())

    fun launch() {
        val device = device()
        device.pressHome()
        val intent = target().packageManager.getLaunchIntentForPackage(PKG)
        assertNotNull("Paulino Desktop has no launcher intent", intent)
        intent!!.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        target().startActivity(intent)
        assertTrue(
            "Desktop did not appear",
            device.wait(Until.hasObject(By.textContains("Paulino")), TIMEOUT)
        )
        val deadline = System.currentTimeMillis() + TIMEOUT
        while (System.currentTimeMillis() < deadline) {
            dismissFirstRunPrompt()
            if (applicationCount() != null || hasText("No matching applications")) return
            Thread.sleep(200)
        }
        assertTrue("Catalog did not finish loading", applicationCount() != null || hasText("No matching applications"))
    }

    /**
     * A fresh install offers notification access in a dialog on its first start. That dialog hides the catalog from
     * UI Automator, so a test that starts on fresh data declines it the way a user would.
     */
    private fun dismissFirstRunPrompt() {
        if (!hasText("Show notifications on the desktop?")) return
        device().findObject(By.text("Not now"))?.click()
        device().waitForIdle(500)
    }

    fun waitText(text: String): UiObject2 {
        val found = device().wait(Until.findObject(By.text(text)), TIMEOUT)
            ?: device().wait(Until.findObject(By.textContains(text)), 1_000)
        assertNotNull("Did not see \"$text\" in ${device().currentPackageName}", found)
        return found!!
    }

    fun clickText(text: String) {
        waitText(text)
        settle(text).click()
    }

    /**
     * Waits until [text] stops moving. A tap while a list is still flinging only stops the fling and does not press
     * the button under it, so a click right after a scroll would be lost.
     */
    private fun settle(text: String): UiObject2 {
        var last: android.graphics.Rect? = null
        repeat(15) {
            val found = device().findObject(By.text(text)) ?: device().findObject(By.textContains(text))
            if (found != null) {
                val bounds = found.visibleBounds
                if (bounds == last) return found
                last = bounds
            }
            Thread.sleep(120)
        }
        return waitText(text)
    }

    fun hasText(text: String): Boolean = device().hasObject(By.text(text))

    fun hasTextContaining(text: String): Boolean = device().hasObject(By.textContains(text))

    fun openControlCenter() {
        repeat(2) {
            dismissFirstRunPrompt()
            val control = device().wait(Until.findObject(By.desc("Control center")), TIMEOUT)
            assertNotNull("Control center is not on screen", control)
            control!!.click()
            if (device().wait(Until.hasObject(By.text("Wi-Fi")), 4_000)) return
        }
        waitText("Wi-Fi")
    }

    fun openSettings() {
        openControlCenter()
        clickText("Settings")
        waitText("Appearance")
    }

    fun scrollUntil(text: String, attempts: Int = 8) {
        val device = device()
        val width = device.displayWidth
        val height = device.displayHeight
        repeat(attempts) {
            if (hasText(text) || hasTextContaining(text)) {
                liftOffBottomEdge(text)
                return
            }
            device.swipe(width / 2, (height * 0.72).toInt(), width / 2, (height * 0.38).toInt(), 40)
            device.waitForIdle(700)
        }
        assertTrue("Did not scroll to \"$text\"", hasText(text) || hasTextContaining(text))
        liftOffBottomEdge(text)
    }

    /**
     * A match that only just scrolled in sits at the bottom edge, where the lines under it are still off screen and a
     * tap can land in the gesture bar. One short swipe moves it up toward the middle.
     */
    private fun liftOffBottomEdge(text: String) {
        val device = device()
        val height = device.displayHeight
        val found = device.findObject(By.text(text)) ?: device.findObject(By.textContains(text)) ?: return
        if (found.visibleBounds.bottom < height * 0.7) return
        val width = device.displayWidth
        device.swipe(width / 2, (height * 0.7).toInt(), width / 2, (height * 0.45).toInt(), 40)
        device.waitForIdle(700)
    }

    fun backToDesktop() {
        val device = device()
        repeat(5) {
            if (hasText("Search applications") || hasText("Type to search")) return
            device.pressBack()
            device.waitForIdle(500)
        }
    }

    fun applicationCount(): Int? {
        val nodes = device().findObjects(By.textContains("applications"))
        for (node in nodes) {
            val match = Regex("""^(\d+) applications""").find(node.text ?: continue) ?: continue
            return match.groupValues[1].toIntOrNull()
        }
        return null
    }

    fun focusSearch() {
        val field = device().findObject(By.text("Search applications"))
            ?: device().findObject(By.text("Type to search"))
            ?: device().findObject(By.textContains("Settings"))
        assertNotNull("Search field is not on screen", field)
        field!!.click()
        device().waitForIdle(400)
    }

    fun typeIntoSearch(text: String) {
        focusSearch()
        shell("input text ${text.replace(" ", "%s")}")
        device().waitForIdle(1_500)
    }

    fun clearSearch() {
        val clear = device().findObject(By.desc("Clear search"))
        if (clear != null) {
            clear.click()
        } else {
            focusSearch()
            repeat(24) { device().pressDelete() }
        }
        device().waitForIdle(500)
    }

    fun startMain(configure: Intent.() -> Unit = {}) {
        val intent = Intent(target(), com.paulinotech.paulinodesktop.MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        intent.configure()
        target().startActivity(intent)
        device().waitForIdle(1_000)
    }

    fun usbPrefs(): String = shell("run-as $PKG cat shared_prefs/usb.xml")

    fun forgetTestCertificate() {
        if (!debuggable()) return
        val xml = try { usbPrefs() } catch (_: RuntimeException) { return }
        val testPin = xml.contains("abababababababab") || xml.contains("cdcdcdcdcdcdcdcd")
        if (!testPin) return
        try {
            launch()
            openSettings()
            scrollUntil("Forget computer certificate")
            clickText("Forget computer certificate")
            device().waitForIdle(800)
        } catch (_: Throwable) {
            // The next launch still reads whatever the provider kept.
        }
    }

    fun setClip(text: String, sensitive: Boolean) {
        val manager = target().getSystemService(ClipboardManager::class.java)
        val clip = ClipData.newPlainText("Paulino hardware test", text)
        if (sensitive && Build.VERSION.SDK_INT >= 33) {
            val extras = clip.description.extras ?: PersistableBundle()
            extras.putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
            clip.description.extras = extras
        }
        manager?.setPrimaryClip(clip)
        device().waitForIdle(600)
    }

    fun component(className: String): ComponentName = ComponentName(PKG, "$PKG.$className")

    fun packageInfo(flags: Int) = target().packageManager.getPackageInfo(PKG, flags)

    fun activity(className: String) = target().packageManager.getActivityInfo(
        component(className),
        PackageManager.MATCH_DISABLED_COMPONENTS
    )
}

internal data class UsbSnapshot(
    val connected: Boolean,
    val configured: Boolean,
    val adb: Boolean,
    val hostConnected: Boolean
)
