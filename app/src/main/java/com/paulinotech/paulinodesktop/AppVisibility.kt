package com.paulinotech.paulinodesktop

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** True between onStart and onStop. Clock and status polling pause while the app is not visible. */
internal object AppVisibility {
    var started by mutableStateOf(false)

    /** How often the battery and network status are read. The hardware tier sets it. */
    var statusPollMs by mutableStateOf(30_000L)
}

internal object Ticker {
    /** Milliseconds until the next whole minute, so the clock changes once a minute and not on a fixed short poll. */
    fun millisToNextMinute(nowMillis: Long): Long = 60_000L - Math.floorMod(nowMillis, 60_000L)
}