package com.paulinotech.paulinodesktop

import android.app.Activity
import android.content.Intent
import android.os.Bundle

/** Notification actions land here. Other apps cannot start it, and it stamps the session token. */
class SessionEntryActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val forward = Intent(this, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        intent?.extras?.let { forward.putExtras(it) }
        SessionGate.stamp(forward)
        startActivity(forward)
        finish()
    }
}
