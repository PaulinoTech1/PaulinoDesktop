package com.paulinotech.paulinocompanion

import kotlin.math.hypot

internal data class PointerPoint(val x: Float, val y: Float)

internal data class ScrollVector(val startX: Float, val startY: Float, val endX: Float, val endY: Float)

/**
 * Pure-Kotlin touchpad pointer math.
 * Converts phone-screen touch deltas into accelerated, clamped monitor coordinates and scroll gestures.
 */
internal object TouchpadEngine {
    const val MIN_SENSITIVITY = 0.6f
    const val MAX_SENSITIVITY = 3.0f
    const val DEFAULT_SENSITIVITY = 1.5f
    const val TAP_SLOP_PX = 16f
    const val TAP_MAX_MS = 220L

    fun clampSensitivity(value: Float): Float = value.coerceIn(MIN_SENSITIVITY, MAX_SENSITIVITY)

    fun centerOf(width: Int, height: Int): PointerPoint =
        PointerPoint(
            x = (width.coerceAtLeast(1) / 2f),
            y = (height.coerceAtLeast(1) / 2f)
        )

    /**
     * Applies a smooth pointer acceleration curve so slow finger moves stay precise
     * while quick flicks cross a 1080p/4K monitor comfortably.
     */
    fun applyDelta(
        current: PointerPoint,
        dx: Float,
        dy: Float,
        sensitivity: Float,
        displayWidth: Int,
        displayHeight: Int
    ): PointerPoint {
        val safeW = displayWidth.coerceAtLeast(1).toFloat()
        val safeH = displayHeight.coerceAtLeast(1).toFloat()
        val gain = clampSensitivity(sensitivity)
        val speed = hypot(dx.toDouble(), dy.toDouble()).toFloat()
        val accel = (1f + (speed / 28f).coerceAtMost(1.8f)) * gain
        val nextX = (current.x + dx * accel).coerceIn(0f, safeW - 1f)
        val nextY = (current.y + dy * accel).coerceIn(0f, safeH - 1f)
        return PointerPoint(nextX, nextY)
    }

    fun isTap(totalDistancePx: Float, durationMs: Long): Boolean =
        totalDistancePx <= TAP_SLOP_PX && durationMs in 0L..TAP_MAX_MS

    /** Computes a bounded vertical scroll gesture centered at the current pointer position. */
    fun scrollGesture(
        at: PointerPoint,
        deltaY: Float,
        displayWidth: Int,
        displayHeight: Int
    ): ScrollVector {
        val safeW = displayWidth.coerceAtLeast(1).toFloat()
        val safeH = displayHeight.coerceAtLeast(1).toFloat()
        val clampedDelta = (deltaY * 1.4f).coerceIn(-safeH * 0.35f, safeH * 0.35f)
        val x = at.x.coerceIn(4f, safeW - 4f)
        val startY = at.y.coerceIn(24f, safeH - 24f)
        val endY = (startY + clampedDelta).coerceIn(8f, safeH - 8f)
        return ScrollVector(x, startY, x, endY)
    }
}
