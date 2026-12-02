package com.paulinotech.paulinodesktop

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HardwareTierTest {
    private val gib = 1024L * 1024 * 1024
    private fun tier(ramGib: Double, cores: Int = 8, lowRam: Boolean = false) =
        TierClassifier.classify(TierSpecs((ramGib * gib).toLong(), lowRam, cores))

    @Test fun ramBoundariesPickTheTier() {
        assertEquals(HardwareTier.MINIMUM, tier(3.99))
        assertEquals(HardwareTier.MODERATE, tier(4.0))
        assertEquals(HardwareTier.MODERATE, tier(5.99))
        assertEquals(HardwareTier.OLDER_FLAGSHIP, tier(6.0))
        assertEquals(HardwareTier.OLDER_FLAGSHIP, tier(9.99))
        assertEquals(HardwareTier.MODERN_FLAGSHIP, tier(10.0))
        assertEquals(HardwareTier.MODERN_FLAGSHIP, tier(16.0))
    }

    @Test fun fourOrFewerCoresIsMinimumWhateverTheRam() {
        assertEquals(HardwareTier.MINIMUM, tier(16.0, cores = 4))
        assertEquals(HardwareTier.MINIMUM, tier(16.0, cores = 2))
        assertEquals(HardwareTier.MODERN_FLAGSHIP, tier(16.0, cores = 5))
    }

    @Test fun lowRamFlagIsMinimumWhateverTheRam() {
        assertEquals(HardwareTier.MINIMUM, tier(16.0, lowRam = true))
    }

    @Test fun unknownRamFallsBackToModerate() {
        assertEquals(HardwareTier.MODERATE, TierClassifier.classify(TierSpecs(0L, false, 8)))
        assertEquals(HardwareTier.MODERATE, TierClassifier.classify(TierSpecs(-1L, false, 8)))
        assertEquals(HardwareTier.MINIMUM, TierClassifier.classify(TierSpecs(0L, true, 8)))
    }

    @Test fun budgetsOnlyGrowWithTheTier() {
        val budgets = HardwareTier.entries.map(TierPolicy::budget)
        assertEquals(listOf(48, 72, 96, 96), budgets.map { it.iconPx })
        assertEquals(listOf(60_000L, 45_000L, 30_000L, 30_000L), budgets.map { it.statusPollMs })
        assertEquals(listOf(4, 6, 8, 8), budgets.map { it.clipLimit })
        assertEquals(listOf(true, false, false, false), budgets.map { it.nanoNotRecommended })
    }

    @Test fun autoUsesTheDetectedTierAndAChoiceOverridesIt() {
        assertEquals(HardwareTier.MODERATE, TierPolicy.effective(TierChoice.AUTO, HardwareTier.MODERATE))
        assertEquals(HardwareTier.MINIMUM, TierPolicy.effective(TierChoice.MINIMUM, HardwareTier.MODERN_FLAGSHIP))
        assertEquals(HardwareTier.MODERN_FLAGSHIP, TierPolicy.effective(TierChoice.MODERN_FLAGSHIP, HardwareTier.MINIMUM))
    }

    @Test fun storedChoicesRoundTripAndDefaultToAuto() {
        TierChoice.entries.forEach { assertEquals(it, TierChoice.parse(it.stored)) }
        assertEquals(TierChoice.AUTO, TierChoice.parse(null))
        assertEquals(TierChoice.AUTO, TierChoice.parse("nonsense"))
    }

    @Test fun reasonNamesTheTierRamAndCores() {
        val specs = TierSpecs((5.5 * gib).toLong(), false, 8)
        assertEquals("Moderate: 5.5 GiB RAM, 8 cores", TierClassifier.reason(specs, HardwareTier.MODERATE))
        assertEquals("Moderate: RAM unknown, 8 cores", TierClassifier.reason(TierSpecs(0, false, 8), HardwareTier.MODERATE))
        assertTrue(TierClassifier.reason(TierSpecs(2 * gib, true, 4), HardwareTier.MINIMUM).endsWith("low-RAM device"))
    }

    @Test fun summaryShowsDetectedAndChosenTiers() {
        val specs = TierSpecs((5.5 * gib).toLong(), false, 8)
        assertEquals("Tier: Moderate: 5.5 GiB RAM, 8 cores (detected)", TierPolicy.summary(TierChoice.AUTO, specs))
        val chosen = TierPolicy.summary(TierChoice.MINIMUM, specs)
        assertEquals("Tier: Minimum (chosen). Detected: Moderate: 5.5 GiB RAM, 8 cores", chosen)
        assertFalse(chosen.contains("Auto"))
    }
}