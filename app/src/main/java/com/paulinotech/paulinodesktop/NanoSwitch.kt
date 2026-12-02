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