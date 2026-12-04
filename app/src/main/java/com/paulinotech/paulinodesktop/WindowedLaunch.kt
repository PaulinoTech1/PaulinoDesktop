package com.paulinotech.paulinodesktop

/**
 * How PD asks for a partial-screen window, using only public APIs.
 *
 * The launch windowing mode is not public (ActivityOptions.setLaunchWindowingMode is @hide @TestApi). Android
 * (TaskLaunchParamsModifier) applies ActivityOptions.setLaunchBounds as a real window only when the launch resolves to
 * freeform: the display area is freeform, or the new task inherits freeform from its source activity on the same
 * display. LauncherApps.startMainActivity has no source activity, so on a monitor whose display area is fullscreen the
 * bounds are only kept as restore bounds and the app opens full screen. Starting the app from PD's own activity makes
 * PD the source, so when PD itself is in a desktop window the new app inherits freeform and gets the requested size.
 * While PD is full screen nothing changes: the app inherits full screen, as before.
 */
internal enum class WindowSnap {
    CENTER,
    LEFT_HALF,
    RIGHT_HALF,
    FULLSCREEN
}

internal object WindowedLaunch {
    /** Only a bounded launch of an app in PD's own profile goes through PD's activity. Other profiles need LauncherApps. */
    fun viaDesktopActivity(hasBounds: Boolean, sameProfile: Boolean): Boolean = hasBounds && sameProfile

    /** A single launch asks for a centered window only on the monitor, never while mirroring, and never when full screen was chosen. */
    fun wantsWindow(fullscreen: Boolean, targetExternal: Boolean, mirroring: Boolean): Boolean =
        !fullscreen && targetExternal && !mirroring

    /** Said once per session after a window was requested while PD is full screen, because Android will not size the app then. */
    fun showFullscreenNote(requestedWindow: Boolean, desktopInWindow: Boolean, alreadyShown: Boolean): Boolean =
        requestedWindow && !desktopInWindow && !alreadyShown

    fun fullscreenNote(label: String): String =
        "Android keeps apps full screen while this desktop is full screen, so $label may have opened full screen."

    const val WORKSPACE_NOTE = "Android keeps apps full screen while this desktop is full screen, so the tiles may not apply."

    const val OPEN_WINDOW = "Open in a window"
    const val SNAP_LEFT = "Snap left half"
    const val SNAP_RIGHT = "Snap right half"
    const val OPEN_FULLSCREEN = "Open full screen"
}
