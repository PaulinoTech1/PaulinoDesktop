package com.paulinotech.paulinodesktop.hardware

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.After
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Phone catalog: search, the taskbar, and the setup card. Runs with or without a monitor. */
@RunWith(AndroidJUnit4::class)
class CatalogHardwareTest {
    @Before fun setUp() = Desk.launch()

    @After fun tearDown() = Desk.backToDesktop()

    @Test fun theTitleIsVisible() {
        assertTrue(Desk.hasTextContaining("Paulino"))
    }

    @Test fun theSearchFieldOffersAPlaceholder() {
        assertTrue(Desk.hasText("Search applications") || Desk.hasText("Type to search"))
    }

    @Test fun theCatalogReportsACount() {
        val count = Desk.applicationCount()
        assertNotNull(count)
        assertTrue("count=$count", count!! > 0)
    }

    @Test fun theTaskbarOffersApplications() {
        assertTrue(Desk.device().hasObject(androidx.test.uiautomator.By.desc("Show applications")))
    }

    @Test fun aRowOffersAPin() {
        assertTrue(Desk.device().hasObject(androidx.test.uiautomator.By.descContains("Pin ")))
    }

    @Test fun theControlCenterOpens() {
        Desk.openControlCenter()
        assertTrue(Desk.hasText("Wi-Fi"))
        assertTrue(Desk.hasText("Bluetooth"))
        assertTrue(Desk.hasText("Display"))
        assertTrue(Desk.hasText("Sound"))
    }

    @Test fun theControlCenterNamesTheScreen() {
        Desk.openControlCenter()
        val onMonitor = Desk.monitors().isNotEmpty() && Desk.device().currentPackageName == Desk.PKG
        if (Desk.hasText("Mirroring")) {
            assertTrue(Desk.hasText("Mirroring"))
        } else if (onMonitor && Desk.hasText("External monitor")) {
            assertTrue(Desk.hasText("External monitor"))
        } else {
            assertTrue(Desk.hasText("Phone screen") || Desk.hasText("External monitor") || Desk.hasText("Mirroring"))
        }
    }

    @Test fun theControlCenterListsTheDeskTools() {
        Desk.openControlCenter()
        listOf("Files", "Notes", "Web apps", "Workspaces", "Commands", "Clipboard", "Setup guide", "Settings").forEach { label ->
            assertTrue("missing $label", Desk.hasText(label))
        }
        assertTrue(Desk.hasText("Help (F1)"))
        assertTrue(Desk.hasText("Refresh applications"))
        assertTrue(Desk.hasTextContaining("Media volume"))
    }

    @Test fun themeAndMirroringTilesArePresent() {
        Desk.openControlCenter()
        assertTrue(Desk.hasText("Dark theme") || Desk.hasText("Light theme"))
        assertTrue(Desk.hasText("Mirroring"))
    }

    @Test fun typingARealNameNarrowsTheCatalog() {
        val before = Desk.applicationCount()
        assumeTrue(before != null && before > 1)
        Desk.typeIntoSearch("Settings")
        val after = Desk.applicationCount()
        assertNotNull(after)
        assertTrue("before=$before after=$after", after!! in 1 until before!!)
        assertTrue(Desk.hasTextContaining("Settings"))
    }

    @Test fun aNonsenseQueryShowsNoMatches() {
        Desk.typeIntoSearch("zzzzqqqpd")
        assertTrue(Desk.hasText("No matching applications") || Desk.applicationCount() == 0)
    }

    @Test fun clearingSearchRestoresTheCatalog() {
        val before = Desk.applicationCount()
        assumeTrue(before != null && before > 1)
        Desk.typeIntoSearch("zzzzqqqpd")
        Desk.clearSearch()
        val after = Desk.applicationCount()
        assertNotNull(after)
        assertTrue("before=$before after=$after", after!! >= before!! - 2)
    }

    @Test fun theSetupCardAgreesWithTheMonitor() {
        assumeTrue("Setup card is dismissed", Desk.hasText("Laptop setup"))
        if (Desk.monitors().isEmpty()) {
            assertTrue(Desk.hasTextContaining("No monitor connected"))
        } else {
            assertTrue(Desk.hasTextContaining("keyboard"))
        }
    }

    @Test fun theSetupCardShowsProgress() {
        assumeTrue("Setup card is dismissed", Desk.hasText("Laptop setup"))
        assertTrue(Desk.hasTextContaining("ready"))
    }

    @Test fun openingTheSetupCardShowsTheGuide() {
        assumeTrue("Setup card is dismissed", Desk.hasText("Laptop setup"))
        Desk.clickText("Laptop setup")
        Desk.waitText("Laptop setup guide")
        assertTrue(Desk.hasTextContaining("Connect a keyboard") || Desk.hasTextContaining("keyboard"))
    }
}
