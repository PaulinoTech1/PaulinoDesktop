package com.paulinotech.paulinodesktop

internal object DisplayTarget {
    fun choose(activityDisplayId: Int, remembered: Int?, connected: Set<Int>, mirroring: Boolean = false): Int {
        if (mirroring) return activityDisplayId
        if (remembered != null && remembered != 0 && remembered in connected) return remembered
        return activityDisplayId
    }

    /**
     * Where the desktop should move itself, or null to stay put. It moves only from the phone (display 0) to a connected
     * monitor, and only with mirroring off. On its own it moves once per monitor connection: [movedTo] is the monitor it
     * already moved to in this process, so it cannot loop and it leaves alone a desktop that Android or the user put on
     * the phone some other way. A tap on its icon in the phone launcher ([launcherAsked]) is different: the desktop belongs
     * on the monitor, so that tap sends it back there even after an earlier move. Unplugging the monitor clears [movedTo],
     * so plugging it back in moves the desktop again.
     */
    fun handoff(activityDisplayId: Int, monitor: Int?, mirroring: Boolean, movedTo: Int?, launcherAsked: Boolean = false): Int? {
        if (mirroring || monitor == null || monitor == 0) return null
        if (activityDisplayId != 0) return null
        if (monitor == movedTo && !launcherAsked) return null
        return monitor
    }

    /**
     * True for a start from a launcher icon (MAIN + LAUNCHER) that this app did not send itself. Its own move to the
     * monitor uses the same action and category, so it carries a marker and never counts.
     */
    fun isLauncherTap(action: String?, launcherCategory: Boolean, fromSelf: Boolean): Boolean =
        action == "android.intent.action.MAIN" && launcherCategory && !fromSelf

    /** A launcher tap is remembered only when it could matter: a monitor is connected and mirroring is off. */
    fun rememberLauncherTap(tap: Boolean, monitor: Int?, mirroring: Boolean): Boolean =
        tap && !mirroring && monitor != null && monitor != 0

    /**
     * The monitor the desktop has already been on during this connection, or [movedTo] unchanged. Being on the monitor
     * counts even when Android put it there (restore after an update or replug), so [handoff] never moves it again.
     */
    fun seenOnMonitor(activityDisplayId: Int, monitor: Int?, movedTo: Int?): Int? =
        if (monitor != null && monitor != 0 && activityDisplayId == monitor) monitor else movedTo

    /** True right after the monitor this process last saw goes away, so the desktop can say why it is on the phone now. */
    fun monitorLost(lastMonitor: Int?, monitor: Int?): Boolean = lastMonitor != null && monitor == null

    /**
     * True when a fresh desktop on the phone may be about to move to the monitor. The mirroring setting is not loaded yet
     * at that point, so the phone shows the plain background instead of drawing a desktop that disappears a moment later.
     */
    fun holdOnPhone(activityDisplayId: Int, monitor: Int?, movedTo: Int?, launcherAsked: Boolean = false): Boolean =
        handoff(activityDisplayId, monitor, mirroring = false, movedTo = movedTo, launcherAsked = launcherAsked) != null

    /**
     * After settings are known, keep the blank hold only if a move is still expected. Mirroring, a failed move, or no
     * monitor all draw the desktop on the phone. The first call uses mirroring=false because that setting is not loaded yet.
     */
    fun stillHold(holding: Boolean, mirroring: Boolean, willMove: Boolean): Boolean =
        holding && !mirroring && willMove

    /**
     * The monitor window may ask the system to keep that display awake only while the desktop is started on a
     * non-default display and the keyguard is not locked. This is never true on the phone (display 0).
     */
    fun keepScreenOn(activityDisplayId: Int, started: Boolean, keyguardLocked: Boolean): Boolean =
        started && activityDisplayId != 0 && !keyguardLocked
}

/** Process-wide, so it survives the activity being recreated or relaunched on the monitor. Cleared when no monitor is connected. */
internal object DisplayHandoff {
    /** The monitor the desktop was moved to or seen on during this connection. */
    var movedTo: Int? = null

    /** The monitor seen at the last display scan in this process, or null. Survives the activity being recreated on unplug. */
    var lastMonitor: Int? = null

    /**
     * A phone-launcher tap is waiting to send the desktop back to the monitor. Process-wide because Android may recreate
     * the activity when it moves the task to the phone. Cleared once the move starts, on unplug, or with mirroring on.
     */
    var launcherAsked: Boolean = false

    /** Extra on this app's own move intent, so that start is never mistaken for a launcher tap. */
    const val EXTRA_SELF_MOVE = "com.paulinotech.paulinodesktop.SELF_MOVE"
}