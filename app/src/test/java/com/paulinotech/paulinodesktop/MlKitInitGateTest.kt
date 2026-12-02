package com.paulinotech.paulinodesktop

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MlKitInitGateTest {
    @Test fun nothingInitializesAtStart() {
        val gate = MlKitInitGate()
        assertFalse(gate.mayInitialize())
        assertFalse(gate.shouldInitializeNow())
    }

    @Test fun noInitBeforeTheScanEvenWhenOptedIn() {
        val gate = MlKitInitGate()
        gate.setOptedIn(true)
        assertFalse(gate.mayInitialize())
        assertFalse(gate.shouldInitializeNow())
    }

    @Test fun noInitWithoutOptInEvenAfterTheScan() {
        val gate = MlKitInitGate()
        gate.scanFinished()
        assertFalse(gate.mayInitialize())
        assertFalse(gate.shouldInitializeNow())
    }

    @Test fun initWhenTheScanFinishesAfterOptIn() {
        val gate = MlKitInitGate()
        gate.setOptedIn(true)
        gate.scanFinished()
        assertTrue(gate.shouldInitializeNow())
    }

    @Test fun initWhenOptInComesAfterTheScan() {
        val gate = MlKitInitGate()
        gate.scanFinished()
        gate.setOptedIn(true)
        assertTrue(gate.shouldInitializeNow())
    }

    @Test fun initHappensOnceAndStaysDoneWhenToggled() {
        val gate = MlKitInitGate()
        gate.scanFinished()
        gate.setOptedIn(true)
        assertTrue(gate.shouldInitializeNow())
        gate.markInitialized()
        assertFalse(gate.shouldInitializeNow())
        gate.setOptedIn(false)
        gate.setOptedIn(true)
        assertFalse(gate.shouldInitializeNow())
        assertTrue(gate.mayInitialize())
    }

    @Test fun turningItOffBlocksFurtherUse() {
        val gate = MlKitInitGate()
        gate.scanFinished()
        gate.setOptedIn(true)
        gate.setOptedIn(false)
        assertFalse(gate.mayInitialize())
        assertFalse(gate.shouldInitializeNow())
    }

    @Test fun aFailedInitCanBeTriedAgain() {
        val gate = MlKitInitGate()
        gate.scanFinished()
        gate.setOptedIn(true)
        assertTrue(gate.shouldInitializeNow())
        assertTrue(gate.shouldInitializeNow())
    }
}