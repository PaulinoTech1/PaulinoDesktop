package com.paulinotech.paulinodesktop

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionSwitcherTest {
    @Test fun recordPutsTheLatestLaunchFirstWithoutDuplicates() {
        val order = SessionSwitcher.record(SessionSwitcher.record(SessionSwitcher.record(emptyList(), "a"), "b"), "a")
        assertEquals(listOf("a", "b"), order)
    }

    @Test fun recordKeepsAtMostTheLimit() {
        var order = emptyList<String>()
        (1..20).forEach { order = SessionSwitcher.record(order, "app$it") }
        assertEquals(SessionSwitcher.LIMIT, order.size)
        assertEquals("app20", order.first())
        assertFalse(order.contains("app1"))
    }

    @Test fun forgetDropsOnlyThatApp() {
        assertEquals(listOf("a", "c"), SessionSwitcher.forget(listOf("a", "b", "c"), "b"))
        assertEquals(listOf("a"), SessionSwitcher.forget(listOf("a"), "missing"))
    }

    @Test fun availableHidesUninstalledAppsAndKeepsOrder() {
        assertEquals(listOf("c", "a"), SessionSwitcher.available(listOf("c", "gone", "a"), setOf("a", "c", "unopened")))
    }

    @Test fun neverListsAnAppThatWasNotOpenedFromTheDesktop() {
        val shown = SessionSwitcher.available(listOf("maps"), setOf("maps", "chrome", "files"))
        assertEquals(listOf("maps"), shown)
    }

    @Test fun firstPressSelectsTheAppLeftMostRecently() {
        assertEquals(0, SessionSwitcher.firstIndex(3, backward = false))
        assertEquals(2, SessionSwitcher.firstIndex(3, backward = true))
        assertEquals(-1, SessionSwitcher.firstIndex(0, backward = false))
    }

    @Test fun stepWrapsBothWays() {
        assertEquals(1, SessionSwitcher.step(0, 3, backward = false))
        assertEquals(0, SessionSwitcher.step(2, 3, backward = false))
        assertEquals(2, SessionSwitcher.step(0, 3, backward = true))
        assertEquals(0, SessionSwitcher.step(0, 1, backward = false))
        assertEquals(-1, SessionSwitcher.step(0, 0, backward = false))
        assertEquals(0, SessionSwitcher.step(9, 3, backward = false))
    }

    @Test fun stepClampsAStaleIndexAfterTheListShrinks() {
        assertEquals(0, SessionSwitcher.step(5, 2, backward = false))
    }

    @Test fun copyIsHonestAboutWhatTheListIs() {
        assertTrue(SessionSwitcher.NOTE.contains("this session"))
        assertTrue(SessionSwitcher.NOTE.contains("may have closed"))
        assertFalse(SessionSwitcher.NOTE.contains("running", ignoreCase = true))
        assertTrue(SessionSwitcher.tileDescription("Maps", selected = true).startsWith("Switch to Maps"))
    }
}
