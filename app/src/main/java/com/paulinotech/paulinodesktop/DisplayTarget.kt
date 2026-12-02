package com.paulinotech.paulinodesktop

internal object DisplayTarget {
    fun choose(activityDisplayId: Int, remembered: Int?, connected: Set<Int>): Int {
        if (remembered != null && remembered != 0 && remembered in connected) return remembered
        return activityDisplayId
    }
}
