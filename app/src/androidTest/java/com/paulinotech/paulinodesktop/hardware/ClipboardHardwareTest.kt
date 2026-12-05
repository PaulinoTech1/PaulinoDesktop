package com.paulinotech.paulinodesktop.hardware

import android.content.ClipData
import android.content.ClipboardManager
import android.os.Build
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Clipboard history on the device. Restores the previous clip when it can. */
@RunWith(AndroidJUnit4::class)
class ClipboardHardwareTest {
    private var previous: String? = null

    @Before fun setUp() {
        val manager = Desk.target().getSystemService(ClipboardManager::class.java)
        previous = manager?.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.text?.toString()
        Desk.launch()
    }

    @After fun tearDown() {
        val manager = Desk.target().getSystemService(ClipboardManager::class.java)
        val restore = previous
        if (restore != null) manager?.setPrimaryClip(ClipData.newPlainText("restore", restore))
        else if (Build.VERSION.SDK_INT >= 28) manager?.clearPrimaryClip()
        Desk.backToDesktop()
    }

    @Test fun aNormalCopyAppearsInTheClipboardSheet() {
        Desk.setClip("pd-hw-visible-marker", sensitive = false)
        Desk.openControlCenter()
        Desk.clickText("Clipboard")
        Desk.waitText("Clipboard & Snippets")
        assertTrue(Desk.hasTextContaining("pd-hw-visible-marker"))
    }

    @Test fun aSensitiveCopyIsNotListed() {
        assumeTrue("Sensitive clips need Android 13", Build.VERSION.SDK_INT >= 33)
        Desk.setClip("pd-hw-secret-marker", sensitive = true)
        Desk.openControlCenter()
        Desk.clickText("Clipboard")
        Desk.waitText("Clipboard & Snippets")
        assertFalse(Desk.hasTextContaining("pd-hw-secret-marker"))
    }

    @Test fun theClipboardSheetClosesWithBack() {
        Desk.openControlCenter()
        Desk.clickText("Clipboard")
        Desk.waitText("Clipboard & Snippets")
        Desk.device().pressBack()
        assertFalse(Desk.hasText("Clipboard & Snippets"))
        assertTrue(Desk.hasText("Search applications") || Desk.hasText("Type to search"))
    }

    @Test fun anEmptyCopyDoesNotCrashTheDesktop() {
        Desk.setClip("   ", sensitive = false)
        Desk.openControlCenter()
        Desk.clickText("Clipboard")
        Desk.waitText("Clipboard & Snippets")
        assertTrue(Desk.hasText("Clipboard & Snippets"))
    }
}
