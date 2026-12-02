package com.paulinotech.paulinodesktop

/** Decides whether on-device Gemini Nano (the Tensor TPU path) may run. It is optional and off until the user turns it on in Settings. */
internal object NanoSwitch {
    fun mayPrepare(enabled: Boolean): Boolean = enabled

    fun mayPrepareOnResume(enabled: Boolean, ready: Boolean): Boolean = enabled && !ready

    fun mayAsk(enabled: Boolean, ready: Boolean, query: String, lexicalHits: Int): Boolean =
        enabled && ready && NanoGate.shouldAsk(query, lexicalHits)

    fun maySuggest(enabled: Boolean, ready: Boolean): Boolean = enabled && ready

    fun text(enabled: Boolean, line: String?): String? = if (enabled) line else null
}

/**
 * Orders ML Kit start-up. ML Kit may be initialized only after the hardware scan has finished and only while the user has
 * turned on-device AI on. Both must hold, in either order. Initialization is one-time and is never undone by turning the switch off.
 */
internal class MlKitInitGate {
    private var scanned = false
    private var optedIn = false
    private var initialized = false

    fun scanFinished() {
        scanned = true
    }

    fun setOptedIn(on: Boolean) {
        optedIn = on
    }

    fun mayInitialize(): Boolean = scanned && optedIn

    /** True while initialization is allowed and has not completed yet. */
    fun shouldInitializeNow(): Boolean = mayInitialize() && !initialized

    fun markInitialized() {
        initialized = true
    }
}