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
        assertTrue(ShellMode.desktopTip(onMonitor = true).contains("Esc or Back"))
        assertFalse(ShellMode.desktopTip(onMonitor = false).contains("Esc or Back"))
    }
}