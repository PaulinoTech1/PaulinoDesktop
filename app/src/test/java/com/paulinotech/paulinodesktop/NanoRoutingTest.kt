package com.paulinotech.paulinodesktop

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NanoRoutingTest {
    private val apps = listOf(NanoChoice("1", "Chrome"), NanoChoice("2", "Settings"), NanoChoice("3", "Files"))
    private val workspaces = listOf(NanoChoice("security", "Security"), NanoChoice("development", "Development"))

    @Test fun shortNamesDoNotAskNanoWhenSearchHits() {
        assertFalse(NanoGate.shouldAsk("ch", 1))
        assertFalse(NanoGate.shouldAsk("chrome", 1))
    }

    @Test fun aSentenceOrAMissAsksNano() {
        assertTrue(NanoGate.shouldAsk("open my development workspace", 1))
        assertTrue(NanoGate.shouldAsk("photos", 0))
        assertFalse(NanoGate.shouldAsk("ok", 0))
    }

    @Test fun parsesAndResolvesAWorkspaceCommand() {
        val parsed = NanoCommands.parse("""{"action":"launch_workspace","target":"development"}""")
        assertEquals(NanoCommand.LaunchWorkspace("development"), parsed?.let { NanoCommands.resolve(it, apps, workspaces) })
    }

    @Test fun rejectsAnUnknownAppAndABareNone() {
        val unknown = NanoCommands.parse("""{"action":"launch_app","target":"9"}""")
        assertNull(unknown?.let { NanoCommands.resolve(it, apps, workspaces) })
        val none = NanoCommands.parse("""{"action":"none","target":""}""")
        assertNull(none?.let { NanoCommands.resolve(it, apps, workspaces) })
    }

    @Test fun suggestionAcceptsAWorkspaceIdAndRejectsNone() {
        assertEquals("security", NanoCommands.suggestedWorkspace("""{"workspace":"security"}""", workspaces))
        assertNull(NanoCommands.suggestedWorkspace("""{"action":"none","target":""}""", workspaces))
    }

    @Test fun pinnedAppsComeFirstInThePromptCatalog() {
        val selected = NanoCatalog.selectApps("files", apps, pinned = setOf("3"))
        assertEquals("3", selected.first().id)
    }

    @Test fun twoWindowsSitSideBySideInsideTheDisplay() {
        val tiles = WindowLayout.tiles(0, 0, 1920, 1080, 2)
        assertEquals(2, tiles.size)
        assertTrue(tiles[0].right < tiles[1].left)
        assertTrue(tiles.all { it.left >= 24 && it.top >= 24 && it.right <= 1896 && it.bottom <= 1056 })
    }

    @Test fun packageHintKeepsTheLastTwoSegments() {
        assertEquals("example.atlas", AppLabels.packageHint("com.example.atlas"))
        assertEquals("paulinotech.atlas", AppLabels.packageHint("dev.paulinotech.atlas"))
    }

    @Test fun rowDetailStaysHiddenForAUniqueApp() {
        assertEquals(null, AppLabels.rowDetail(showProfile = false, profileLabel = "Personal", packageName = "com.google.android.calculator", duplicateLabel = false))
    }

    @Test fun rowDetailShowsAShortHintOnlyWhenTheLabelIsShared() {
        assertEquals("android.calculator", AppLabels.rowDetail(showProfile = false, profileLabel = "Personal", packageName = "com.google.android.calculator", duplicateLabel = true))
        assertEquals("Personal", AppLabels.rowDetail(showProfile = true, profileLabel = "Personal", packageName = "com.google.android.calculator", duplicateLabel = false))
        assertEquals("Work · android.calculator", AppLabels.rowDetail(showProfile = true, profileLabel = "Work", packageName = "com.google.android.calculator", duplicateLabel = true))
    }

    @Test fun oneWindowUsesTheInsetDisplay() {
        assertEquals(listOf(WindowTile(24, 24, 1896, 1056)), WindowLayout.tiles(0, 0, 1920, 1080, 1))
    }
}
