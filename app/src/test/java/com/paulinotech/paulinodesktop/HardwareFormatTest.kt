package com.paulinotech.paulinodesktop

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HardwareFormatTest {
    private val gb = 1024L * 1024 * 1024
    private val sample = HardwareSnapshot(
        manufacturer = "Google", brand = "google", model = "Pixel 10 Pro XL", device = "blazer",
        androidRelease = "17", sdkInt = 37, socManufacturer = "Google", socModel = "Tensor G5",
        totalRamBytes = 16 * gb, availableRamBytes = 6 * gb, lowMemory = false, lowMemoryThresholdBytes = gb / 4,
        lowRamDevice = false, cpuCores = 8, heapLimitBytes = 512L * 1024 * 1024,
        storageFreeBytes = 100 * gb, storageTotalBytes = 256 * gb,
        displays = listOf(DisplayLine(0, "Built-in", 1344, 2992, 480, true), DisplayLine(3, "V156F1", 1920, 1080, 160, false))
    )

    @Test fun formatsByteSizes() {
        assertEquals("unknown", HardwareFormat.bytes(0))
        assertEquals("512 MB", HardwareFormat.bytes(512L * 1024 * 1024))
        assertEquals("1.5 GB", HardwareFormat.bytes(gb + gb / 2))
    }

    @Test fun identityDoesNotRepeatTheMaker() {
        assertEquals("Google Pixel 10 Pro XL (blazer)", HardwareFormat.identity(sample))
        assertEquals("Pixel 10 Pro XL", HardwareFormat.identity(sample.copy(manufacturer = "Pixel", device = "")))
        assertEquals("Samsung SM-S928B", HardwareFormat.identity(sample.copy(manufacturer = "samsung".replaceFirstChar(Char::uppercase), model = "SM-S928B", device = "sm-s928b")))
    }

    @Test fun chipIsMissingBelowApi31OrWhenUnknown() {
        assertEquals("Google Tensor G5", HardwareFormat.chip(sample))
        assertNull(HardwareFormat.chip(sample.copy(socManufacturer = null, socModel = null)))
        assertNull(HardwareFormat.chip(sample.copy(socManufacturer = "unknown", socModel = "")))
    }

    @Test fun listsEveryDisplayAndMarksTheCurrentOne() {
        val lines = HardwareFormat.lines(sample).filter { it.first == "Display" }.map { it.second }
        assertEquals(listOf("Display 0 (this window): 1344 x 2992 px, 480 dpi", "Display 3: 1920 x 1080 px, 160 dpi"), lines)
    }

    @Test fun reportsLowMemoryAndLowRam() {
        val low = HardwareFormat.lines(sample.copy(lowMemory = true, lowRamDevice = true)).toMap()
        assertTrue(low.getValue("Memory").contains("low (threshold 256 MB)"))
        assertEquals("yes", low.getValue("Low-RAM device"))
        assertEquals("6.0 GB free of 16.0 GB", HardwareFormat.lines(sample).toMap().getValue("Memory"))
    }

    @Test fun smallerIconsOnLowRamOrSmallHeap() {
        assertEquals(96, HardwareFormat.iconSizePx(false, 512L * 1024 * 1024))
        assertEquals(72, HardwareFormat.iconSizePx(true, 512L * 1024 * 1024))
        assertEquals(72, HardwareFormat.iconSizePx(false, 128L * 1024 * 1024))
    }
}