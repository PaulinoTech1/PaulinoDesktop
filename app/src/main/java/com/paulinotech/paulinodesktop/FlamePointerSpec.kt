package com.paulinotech.paulinodesktop

/**
 * Metrics for the still flaming-arrow pointer bitmap (128px source, shown at [SIZE_DP]).
 * The hotspot is the arrow tip. Small black flames sit at the back, away from the tip.
 */
object FlamePointerSpec {
    const val SIZE_DP = 32
    const val DESIGN_PX = 128
    const val HOTSPOT_X = 11f
    const val HOTSPOT_Y = 7f

    /** Flames start around this x in design pixels; the tip is far to the left. */
    const val FLAME_MIN_X = 64f

    const val ARROW_FILL = 0xFFF8F8F8.toInt()
    const val ARROW_EDGE = 0xFF141414.toInt()
    const val FLAME_FILL = 0xFF0C0C0C.toInt()
    const val FLAME_EDGE = 0xFFF7ECCC.toInt()
}
