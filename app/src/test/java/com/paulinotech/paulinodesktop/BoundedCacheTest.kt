package com.paulinotech.paulinodesktop

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BoundedCacheTest {
    private fun lru(max: Long) = BoundedLru<String, Int>(max) { it.toLong() }

    @Test fun totalWeightNeverPassesTheBound() {
        val cache = lru(10)
        listOf("a" to 4, "b" to 4, "c" to 4, "d" to 4).forEach { cache.put(it.first, it.second) }
        assertTrue(cache.totalWeight() <= 10)
        assertEquals(2, cache.size())
    }

    @Test fun theLeastRecentlyUsedEntryGoesFirst() {
        val cache = lru(8)
        cache.put("a", 4)
        cache.put("b", 4)
        cache.get("a")
        cache.put("c", 4)
        assertNull(cache.get("b"))
        assertEquals(listOf("a", "c"), cache.keysOldestFirst())
    }

    @Test fun replacingAKeyReplacesItsWeight() {
        val cache = lru(10)
        cache.put("a", 6)
        cache.put("a", 3)
        assertEquals(3L, cache.totalWeight())
        assertEquals(1, cache.size())
    }

    @Test fun anItemHeavierThanTheBoundIsNotKept() {
        val cache = lru(5)
        cache.put("a", 3)
        cache.put("big", 6)
        assertNull(cache.get("big"))
        assertEquals(3, cache.get("a"))
    }

    @Test fun clearEmptiesTheCache() {
        val cache = lru(5)
        cache.put("a", 3)
        cache.clear()
        assertEquals(0, cache.size())
        assertEquals(0L, cache.totalWeight())
    }

    @Test fun theIconBudgetHoldsAboutOneHundredMaxSizeIcons() {
        val perIcon = 144L * 144 * 4
        val count = IconLoader.MAX_BYTES / perIcon
        assertTrue(count in 90..110)
    }

    @Test fun aLabelIsLoadedOncePerPackage() {
        var loads = 0
        val labels = LabelCache(2) { loads++; "label of $it" }
        assertEquals("label of a", labels.get("a"))
        assertEquals("label of a", labels.get("a"))
        assertEquals(1, loads)
        labels.clear()
        labels.get("a")
        assertEquals(2, loads)
    }

    @Test fun theLabelCacheIsBounded() {
        var loads = 0
        val labels = LabelCache(2) { loads++; it }
        labels.get("a"); labels.get("b"); labels.get("c")
        labels.get("a")
        assertEquals(4, loads)
    }

    private class FakeClock {
        val scheduled = mutableListOf<Pair<Long, Runnable>>()
        val cancelled = mutableListOf<Runnable>()
        fun debouncer(delayMs: Long) = Debouncer(delayMs, { delay, task -> scheduled += delay to task }, { cancelled += it })
    }

    @Test fun aBurstRunsOnlyTheLastAction() {
        val clock = FakeClock()
        val debounce = clock.debouncer(250L)
        val ran = mutableListOf<Int>()
        (1..3).forEach { n -> debounce.trigger { ran += n } }
        assertEquals(3, clock.scheduled.size)
        assertEquals(2, clock.cancelled.size)
        assertTrue(clock.scheduled.all { it.first == 250L })
        clock.cancelled.forEach { assertFalse(it === clock.scheduled.last().second) }
        clock.scheduled.last().second.run()
        assertEquals(listOf(3), ran)
    }

    @Test fun cancelDropsThePendingAction() {
        val clock = FakeClock()
        val debounce = clock.debouncer(250L)
        debounce.trigger { }
        debounce.cancel()
        assertEquals(1, clock.cancelled.size)
        debounce.cancel()
        assertEquals(1, clock.cancelled.size)
    }
}