package com.paulinotech.paulinodesktop

internal object DisplayTarget {
    fun choose(activityDisplayId: Int, remembered: Int?, connected: Set<Int>, mirroring: Boolean = false): Int {
        if (mirroring) return activityDisplayId
        if (remembered != null && remembered != 0 && remembered in connected) return remembered
        return activityDisplayId
    }
}
