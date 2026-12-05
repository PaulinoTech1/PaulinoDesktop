package com.paulinotech.paulinodesktop

import android.content.Intent
import java.security.MessageDigest
import java.security.SecureRandom

/**
 * The launcher activity is exported, so any app can start it and attach extras. Session actions are
 * honored only when they carry the token this process made. The token is added by
 * [SessionEntryActivity], which is not exported, or by this app when it moves its own window.
 */
internal object SessionGate {
    const val EXTRA_TOKEN = "com.paulinotech.paulinodesktop.SESSION_TOKEN"

    private val token: String = ByteArray(16).also { SecureRandom().nextBytes(it) }
        .joinToString("") { "%02x".format(it) }

    fun stamp(intent: Intent): Intent = intent.putExtra(EXTRA_TOKEN, token)

    /** True only for a token this process issued. */
    fun matches(presented: String?): Boolean {
        if (presented == null || presented.length != token.length) return false
        return MessageDigest.isEqual(presented.toByteArray(Charsets.UTF_8), token.toByteArray(Charsets.UTF_8))
    }

    /** True only for a token this process issued. The token extra is removed either way. */
    fun accept(intent: Intent?): Boolean {
        if (intent == null) return false
        val presented = intent.getStringExtra(EXTRA_TOKEN)
        intent.removeExtra(EXTRA_TOKEN)
        return matches(presented)
    }

    internal fun tokenForTest(): String = token
}
