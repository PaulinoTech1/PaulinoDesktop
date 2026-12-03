package com.paulinotech.paulinodesktop

/**
 * Screen mirroring mode is for phones whose monitor only mirrors the phone screen, so no second display can host other apps.
 * It is optional and off by default. These rules are pure so they can be tested without a device.
 */
internal object ScreenMirror {
    private const val DESKTOP_MIN_DP = 720f
    private const val MIRROR_MIN_DP = 600f
    private const val SHORT_HEIGHT_DP = 480f

    /** The desktop layout needs 720 dp of width. While mirroring, a landscape window 600 dp or wider also gets it. */
    fun useDesktopLayout(widthDp: Float, heightDp: Float, mirroring: Boolean): Boolean =
        widthDp >= DESKTOP_MIN_DP || (mirroring && widthDp >= MIRROR_MIN_DP && heightDp < widthDp)

    /** A landscape phone screen is short, so the top bar and dock shrink. Only while mirroring. */
    fun shortChrome(heightDp: Float, mirroring: Boolean): Boolean = mirroring && heightDp < SHORT_HEIGHT_DP

    fun statusLine(mirroring: Boolean): String? =
        if (mirroring) "Screen mirroring: the desktop and apps stay on the phone, and the monitor shows the same screen." else null

    /**
     * Settings copy for the mirroring switch. Distinct from the monitor tip, which is for a real second display
     * where apps open full screen on the monitor itself.
     */
    const val SETTINGS_BLURB =
        "Use this when the monitor can only show the phone screen, not a second desktop. The desktop stays on the phone in landscape, and apps open on the phone, so they appear on the mirrored monitor too. It is off by default."
}