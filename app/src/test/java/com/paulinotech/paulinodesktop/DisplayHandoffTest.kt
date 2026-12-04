package com.paulinotech.paulinodesktop

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DisplayHandoffTest {
    @Test fun movesFromThePhoneToANewlyConnectedMonitor() {
        assertEquals(5, DisplayTarget.handoff(activityDisplayId = 0, monitor = 5, mirroring = false, movedTo = null))
    }

    @Test fun staysOnThePhoneWithoutAMonitor() {
        assertNull(DisplayTarget.handoff(activityDisplayId = 0, monitor = null, mirroring = false, movedTo = null))
        assertNull(DisplayTarget.handoff(activityDisplayId = 0, monitor = 0, mirroring = false, movedTo = null))
    }

    @Test fun mirroringKeepsTheDesktopOnThePhone() {
        assertNull(DisplayTarget.handoff(activityDisplayId = 0, monitor = 5, mirroring = true, movedTo = null))
    }

    @Test fun alreadyOnTheMonitorDoesNothing() {
        assertNull(DisplayTarget.handoff(activityDisplayId = 5, monitor = 5, mirroring = false, movedTo = 5))
        assertNull(DisplayTarget.handoff(activityDisplayId = 5, monitor = 5, mirroring = false, movedTo = null))
    }

    @Test fun movesOnlyOncePerConnectionSoItNeverLoopsOrFightsTheUser() {
        // After one move, bringing the desktop back to the phone keeps it there.
        assertNull(DisplayTarget.handoff(activityDisplayId = 0, monitor = 5, mirroring = false, movedTo = 5))
    }

    @Test fun replugMovesAgain() {
        // Unplugging clears movedTo; the monitor often comes back with a new id.
        assertEquals(5, DisplayTarget.handoff(activityDisplayId = 0, monitor = 5, mirroring = false, movedTo = null))
        assertEquals(7, DisplayTarget.handoff(activityDisplayId = 0, monitor = 7, mirroring = false, movedTo = 5))
    }

    @Test fun unpluggedMonitorFallsBackToTheCurrentDisplayForLaunches() {
        assertEquals(0, DisplayTarget.choose(activityDisplayId = 0, remembered = 5, connected = setOf(0)))
    }

    @Test fun phoneHoldsItsDrawingOnlyWhileAMoveMayHappen() {
        assertTrue(DisplayTarget.holdOnPhone(activityDisplayId = 0, monitor = 5, movedTo = null))
        assertFalse(DisplayTarget.holdOnPhone(activityDisplayId = 0, monitor = null, movedTo = null))
        assertFalse(DisplayTarget.holdOnPhone(activityDisplayId = 5, monitor = 5, movedTo = null))
        // Brought back to the phone after a move: draw right away, it will not move again.
        assertFalse(DisplayTarget.holdOnPhone(activityDisplayId = 0, monitor = 5, movedTo = 5))
        // Display 0 is the phone, not a monitor.
        assertFalse(DisplayTarget.holdOnPhone(activityDisplayId = 0, monitor = 0, movedTo = null))
    }

    @Test fun holdIsReleasedOnceSettingsAreKnownIfTheDesktopWillStayOnThePhone() {
        // Cold start on the phone with a monitor: keep holding while the move is still expected.
        assertTrue(DisplayTarget.stillHold(holding = true, mirroring = false, willMove = true))
        // Move failed, or there is no monitor.
        assertFalse(DisplayTarget.stillHold(holding = true, mirroring = false, willMove = false))
        // Mirroring on: draw the landscape desktop on the phone, even if a monitor is attached.
        assertFalse(DisplayTarget.stillHold(holding = true, mirroring = true, willMove = true))
        // Already drawing (no monitor, or the user brought the desktop back): do not start holding later.
        assertFalse(DisplayTarget.stillHold(holding = false, mirroring = false, willMove = true))
        assertFalse(DisplayTarget.stillHold(holding = false, mirroring = false, willMove = false))
    }

    @Test fun saysSoOnlyWhenTheMonitorItSawGoesAway() {
        assertTrue(DisplayTarget.monitorLost(lastMonitor = 6, monitor = null))
        assertFalse(DisplayTarget.monitorLost(lastMonitor = null, monitor = null))
        assertFalse(DisplayTarget.monitorLost(lastMonitor = 6, monitor = 6))
        assertFalse(DisplayTarget.monitorLost(lastMonitor = null, monitor = 6))
    }

    @Test fun theTipOnTheMonitorSaysHowToComeBack() {
        val monitor = ShellMode.desktopTip(onMonitor = true)
        assertTrue(monitor.contains("Press Back in an app to return here"))
        // Esc goes to the focused app; it did not return from Calculator in testing, so the tip does not promise it.
        assertFalse(monitor.contains("Esc"))
        assertFalse(ShellMode.desktopTip(onMonitor = false).contains("Press Back"))
    }

    @Test fun beingOnTheMonitorCountsAsMovedEvenWhenAndroidPutItThere() {
        // After an update or replug, Android restores the desktop on the monitor; this process never moved it.
        assertEquals(6, DisplayTarget.seenOnMonitor(activityDisplayId = 6, monitor = 6, movedTo = null))
        // On the phone, nothing new is learned.
        assertNull(DisplayTarget.seenOnMonitor(activityDisplayId = 0, monitor = 6, movedTo = null))
        assertEquals(6, DisplayTarget.seenOnMonitor(activityDisplayId = 0, monitor = 6, movedTo = 6))
        // No monitor, or display 0 reported as the monitor, never records anything.
        assertNull(DisplayTarget.seenOnMonitor(activityDisplayId = 0, monitor = null, movedTo = null))
        assertNull(DisplayTarget.seenOnMonitor(activityDisplayId = 0, monitor = 0, movedTo = null))
        // A new monitor id after replug replaces the old one only once the desktop is on it.
        assertEquals(5, DisplayTarget.seenOnMonitor(activityDisplayId = 0, monitor = 7, movedTo = 5))
        assertEquals(7, DisplayTarget.seenOnMonitor(activityDisplayId = 7, monitor = 7, movedTo = 5))
    }

    @Test fun launchOnThePhoneWhileTheDesktopIsOnTheMonitorDoesNotOpenASecondOne() {
        // Restored on monitor 6 by Android, then put on the phone some other way (not a launcher tap): it is left there.
        var movedTo: Int? = null
        movedTo = DisplayTarget.seenOnMonitor(activityDisplayId = 6, monitor = 6, movedTo = movedTo)
        // Now on the phone: no move back, no hold, it draws right away.
        movedTo = DisplayTarget.seenOnMonitor(activityDisplayId = 0, monitor = 6, movedTo = movedTo)
        assertNull(DisplayTarget.handoff(activityDisplayId = 0, monitor = 6, mirroring = false, movedTo = movedTo))
        assertFalse(DisplayTarget.holdOnPhone(activityDisplayId = 0, monitor = 6, movedTo = movedTo))
    }

    @Test fun firstConnectStillMovesOnceThenNeverAgain() {
        var movedTo: Int? = null
        movedTo = DisplayTarget.seenOnMonitor(activityDisplayId = 0, monitor = 6, movedTo = movedTo)
        val target = DisplayTarget.handoff(activityDisplayId = 0, monitor = 6, mirroring = false, movedTo = movedTo)
        assertEquals(6, target)
        movedTo = target
        // A second start, before or after the desktop lands on the monitor, does not move again.
        assertNull(DisplayTarget.handoff(activityDisplayId = 0, monitor = 6, mirroring = false, movedTo = movedTo))
        movedTo = DisplayTarget.seenOnMonitor(activityDisplayId = 6, monitor = 6, movedTo = movedTo)
        assertNull(DisplayTarget.handoff(activityDisplayId = 6, monitor = 6, mirroring = false, movedTo = movedTo))
    }

    @Test fun launcherTapSendsTheDesktopBackToTheMonitor() {
        // Already moved once this connection, then the phone launcher pulled it to the phone. The tap sends it back.
        assertEquals(6, DisplayTarget.handoff(activityDisplayId = 0, monitor = 6, mirroring = false, movedTo = 6, launcherAsked = true))
        assertTrue(DisplayTarget.holdOnPhone(activityDisplayId = 0, monitor = 6, movedTo = 6, launcherAsked = true))
    }

    @Test fun launcherTapNeverMovesWithMirroringWithoutAMonitorOrWhenAlreadyThere() {
        assertNull(DisplayTarget.handoff(activityDisplayId = 0, monitor = 6, mirroring = true, movedTo = 6, launcherAsked = true))
        assertNull(DisplayTarget.handoff(activityDisplayId = 0, monitor = null, mirroring = false, movedTo = null, launcherAsked = true))
        assertNull(DisplayTarget.handoff(activityDisplayId = 6, monitor = 6, mirroring = false, movedTo = 6, launcherAsked = true))
    }

    @Test fun onlyARealLauncherTapCounts() {
        assertTrue(DisplayTarget.isLauncherTap("android.intent.action.MAIN", launcherCategory = true, fromSelf = false))
        assertFalse(DisplayTarget.isLauncherTap("android.intent.action.MAIN", launcherCategory = true, fromSelf = true))
        assertFalse(DisplayTarget.isLauncherTap("android.intent.action.MAIN", launcherCategory = false, fromSelf = false))
        assertFalse(DisplayTarget.isLauncherTap(null, launcherCategory = false, fromSelf = false))
        assertTrue(DisplayTarget.rememberLauncherTap(tap = true, monitor = 6, mirroring = false))
        assertFalse(DisplayTarget.rememberLauncherTap(tap = true, monitor = 6, mirroring = true))
        assertFalse(DisplayTarget.rememberLauncherTap(tap = true, monitor = null, mirroring = false))
        assertFalse(DisplayTarget.rememberLauncherTap(tap = false, monitor = 6, mirroring = false))
    }

    @Test fun unplugThenReplugMovesAgainButMirroringNeverDoes() {
        // Unplug clears movedTo (scanDisplays sets it to null when no monitor is connected).
        val afterUnplug: Int? = null
        assertEquals(8, DisplayTarget.handoff(activityDisplayId = 0, monitor = 8, mirroring = false, movedTo = afterUnplug))
        assertNull(DisplayTarget.handoff(activityDisplayId = 0, monitor = 8, mirroring = true, movedTo = afterUnplug))
        assertFalse(DisplayTarget.stillHold(holding = true, mirroring = true, willMove = true))
    }

    @Test fun keepScreenOnOnlyOnAStartedUnlockedMonitor() {
        assertTrue(DisplayTarget.keepScreenOn(activityDisplayId = 8, started = true, keyguardLocked = false))
        assertFalse(DisplayTarget.keepScreenOn(activityDisplayId = 0, started = true, keyguardLocked = false))
        assertFalse(DisplayTarget.keepScreenOn(activityDisplayId = 8, started = false, keyguardLocked = false))
        assertFalse(DisplayTarget.keepScreenOn(activityDisplayId = 8, started = true, keyguardLocked = true))
    }
}
