package com.paulinotech.paulinodesktop

import android.content.ClipData
import android.content.ClipDescription
import android.os.Build
import android.os.PersistableBundle

/** Hides one-time codes before they are drawn on the desktop. */
internal object SensitiveText {
    private val labeled = Regex(
        """(?i)\b(code|otp|pin|passcode|verification(?: code)?|2fa)\b[^0-9]{0,16}(\d{4,8})\b"""
    )
    private val sixDigits = Regex("""(?<!\d)(\d{6})(?!\d)""")

    fun redact(raw: String): String {
        val withoutLabeled = labeled.replace(raw) { match ->
            match.value.replace(match.groupValues[2], "•".repeat(match.groupValues[2].length))
        }
        return sixDigits.replace(withoutLabeled) { "•".repeat(it.value.length) }
    }
}

/**
 * What the top bar may show from one notification. Secret notifications keep the app name only.
 * Private ones keep a redacted title and drop the message body. Public ones keep both, still redacted.
 */
internal object NotificationPreview {
    fun visible(app: String, title: String, body: String, visibility: Int): Pair<String, String> {
        val safeTitle = SensitiveText.redact(title).ifBlank { app }
        return when (visibility) {
            android.app.Notification.VISIBILITY_SECRET -> app to ""
            android.app.Notification.VISIBILITY_PUBLIC -> safeTitle to SensitiveText.redact(body)
            else -> safeTitle to ""
        }
    }
}

/** Clipboard items the system marked sensitive are not kept, and copies this app writes stay marked. */
internal object ClipPrivacy {
    fun isSensitive(sdk: Int, extras: PersistableBundle?): Boolean {
        if (sdk < 33 || extras == null) return false
        return extras.getBoolean(ClipDescription.EXTRA_IS_SENSITIVE, false)
    }

    fun markSensitive(clip: ClipData) {
        if (Build.VERSION.SDK_INT < 33) return
        val bundle = clip.description.extras ?: PersistableBundle()
        bundle.putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
        clip.description.extras = bundle
    }
}
