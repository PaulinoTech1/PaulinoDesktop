package com.paulinotech.paulinodesktop

import org.junit.Assert.assertEquals
import org.junit.Test

class CatalogOrderTest {
    @Test fun favoritesThenRecentsThenTheRest() {
        val ordered = CatalogOrder.arrange(
            listOf("a", "b", "c", "d"),
            favorites = listOf("c"),
            recents = listOf("b", "d")
        )
        assertEquals(listOf("c", "b", "d", "a"), ordered)
    }

    @Test fun favoriteIsNotRepeatedAsRecent() {
        val ordered = CatalogOrder.arrange(listOf("a", "b"), favorites = listOf("a"), recents = listOf("a", "b"))
        assertEquals(listOf("a", "b"), ordered)
    }

    @Test fun missingKeysAreDropped() {
        assertEquals(listOf("a"), CatalogOrder.arrange(listOf("a"), favorites = listOf("gone"), recents = listOf("also-gone")))
    }
}

class ProfileLabelsTest {
    @Test fun workAndPrivateBadgesCollapseToShortNames() {
        assertEquals("Work", ProfileLabels.fromBadge("App (Work)"))
        assertEquals("Private", ProfileLabels.fromBadge("App (Private)"))
    }

    @Test fun unknownBadgeKeepsTheProfileWord() {
        assertEquals("Profile", ProfileLabels.fromBadge("App"))
        assertEquals("Clone", ProfileLabels.fromBadge("App (Clone)"))
    }
}
