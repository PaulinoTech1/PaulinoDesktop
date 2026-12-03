package com.paulinotech.paulinodesktop

import java.util.Locale

/** The few specs the tiers are decided from. Nothing here names a maker, brand, or model. */
internal data class TierSpecs(val totalRamBytes: Long, val lowRamDevice: Boolean, val cpuCores: Int)

/** This app's own tiers. They are not official Android or vendor device classes. Every feature works on every tier. */
internal enum class HardwareTier(val label: String) {
    MINIMUM("Minimum"),
    MODERATE("Moderate"),
    OLDER_FLAGSHIP("Older flagship"),
    MODERN_FLAGSHIP("Modern flagship")
}

/** What the user picked in Settings. Auto uses the detected tier. */
internal enum class TierChoice(val label: String, val stored: String, val tier: HardwareTier?) {
    AUTO("Auto", "auto", null),
    MINIMUM("Minimum", "minimum", HardwareTier.MINIMUM),
    MODERATE("Moderate", "moderate", HardwareTier.MODERATE),
    OLDER_FLAGSHIP("Older flagship", "older_flagship", HardwareTier.OLDER_FLAGSHIP),
    MODERN_FLAGSHIP("Modern flagship", "modern_flagship", HardwareTier.MODERN_FLAGSHIP);

    companion object {
        fun parse(stored: String?): TierChoice = entries.firstOrNull { it.stored == stored } ?: AUTO
    }
}

/**
 * The resource budget is the same on every tier. A stronger phone is not a reason to spend more.
 * Icons are decoded for the size they are drawn at on this screen, never from the tier.
 */
internal object ResourceBudget {
    /** The largest icon the app draws, in dp. */
    const val ICON_DP = 48
    /** Icons never decode above this, which is the 3x density size of the largest icon. */
    const val ICON_MAX_PX = 144
    const val CLIP_LIMIT = 4
    /** Top-level files listed from the chosen folder. The desktop shows a shorter visible slice. */
    const val FOLDER_LIMIT = 48

    fun iconPx(density: Float): Int =
        Math.ceil((ICON_DP * density).toDouble()).toInt().coerceIn(ICON_DP, ICON_MAX_PX)
}

internal object TierClassifier {
    private const val GIB = 1024L * 1024 * 1024
    const val MODERATE_FROM_BYTES = 4 * GIB
    const val OLDER_FLAGSHIP_FROM_BYTES = 6 * GIB
    const val MODERN_FLAGSHIP_FROM_BYTES = 10 * GIB
    const val MINIMUM_MAX_CORES = 4

    /**
     * Minimum: low-RAM device, total RAM under 4 GiB, or 4 or fewer cores.
     * Moderate: 4 GiB to under 6 GiB. Older flagship: 6 GiB to under 10 GiB. Modern flagship: 10 GiB or more.
     * Total RAM that reads as zero or negative is unknown and falls back to Moderate.
     */
    fun classify(specs: TierSpecs): HardwareTier {
        val ramKnown = specs.totalRamBytes > 0L
        return when {
            specs.lowRamDevice -> HardwareTier.MINIMUM
            specs.cpuCores <= MINIMUM_MAX_CORES -> HardwareTier.MINIMUM
            !ramKnown -> HardwareTier.MODERATE
            specs.totalRamBytes < MODERATE_FROM_BYTES -> HardwareTier.MINIMUM
            specs.totalRamBytes < OLDER_FLAGSHIP_FROM_BYTES -> HardwareTier.MODERATE
            specs.totalRamBytes < MODERN_FLAGSHIP_FROM_BYTES -> HardwareTier.OLDER_FLAGSHIP
            else -> HardwareTier.MODERN_FLAGSHIP
        }
    }

    /** A short reason for the detected tier, for example "Moderate: 5.6 GiB RAM, 8 cores". */
    fun reason(specs: TierSpecs, tier: HardwareTier): String {
        val ram = if (specs.totalRamBytes > 0L) "${HardwareFormat.bytes(specs.totalRamBytes)} RAM" else "RAM unknown"
        val parts = mutableListOf(ram, "${specs.cpuCores} cores")
        if (specs.lowRamDevice) parts += "low-RAM device"
        return "${tier.label}: ${parts.joinToString(", ")}"
    }
}

internal object TierPolicy {
    fun effective(choice: TierChoice, detected: HardwareTier): HardwareTier = choice.tier ?: detected

    /** Gemini Nano stays off by default and user-controlled on every tier. Settings only notes it on the smallest tier. */
    fun nanoNotRecommended(tier: HardwareTier): Boolean = tier == HardwareTier.MINIMUM
    /** The Settings line: the tier in use, and the detected tier when the user chose another one. */
    fun summary(choice: TierChoice, specs: TierSpecs): String {
        val detected = TierClassifier.classify(specs)
        val reason = TierClassifier.reason(specs, detected)
        val chosen = choice.tier ?: return "Tier: $reason (detected)"
        return "Tier: ${chosen.label} (chosen). Detected: $reason"
    }
}