package com.paulinotech.paulinodesktop

import org.junit.Assert.assertEquals
import org.junit.Test

class AppSearchTest {
    @Test fun prefixRanksBeforeSubstring() {
        val result = AppSearch.filter(listOf("My Browser", "Browser"), "bro", { it }, { "" })
        assertEquals(listOf("Browser", "My Browser"), result)
    }

    @Test fun searchIgnoresCaseAndOuterSpace() {
        assertEquals(listOf("Browser"), AppSearch.filter(listOf("Browser"), "  BROW  ", { it }, { "" }))
    }

    @Test fun favoriteRanksAheadOfAnotherPrefix() {
        val result = AppSearch.filter(listOf("Settings", "Setup"), "set", { it }, { "" }, { it == "Setup" })
        assertEquals(listOf("Setup", "Settings"), result)
    }

    @Test fun oneLetterTypoStillFindsTheName() {
        assertEquals(listOf("Settings"), AppSearch.filter(listOf("Settings", "Calculator"), "setings", { it }, { "" }))
    }
}

class ShortcutSlotsTest {
    private val profiles = listOf(
        WorkspaceProfile("security", "Security", emptyList()),
        WorkspaceProfile("custom", "Lab", emptyList())
    )

    @Test fun unsetSlotUsesTheOriginalProfile() {
        val resolved = ShortcutSlots.resolve(listOf(null, null, null), profiles, 0)
        assertEquals("security", resolved?.id)
    }

    @Test fun assignedSlotFollowsTheChosenWorkspace() {
        val resolved = ShortcutSlots.resolve(listOf("custom", null, null), profiles, 0)
        assertEquals("custom", resolved?.id)
    }

    @Test fun deletedAssignmentDoesNotFallBack() {
        val resolved = ShortcutSlots.resolve(listOf("missing", null, null), profiles, 0)
        assertEquals(null, resolved)
    }
}
