package com.paulinotech.paulinodesktop

import androidx.core.app.NotificationManagerCompat

/** Whether Android will actually show the session notification, and what Settings should say about it. */
internal object SessionNotice {
    /** The app's notifications are off, or the user turned this channel off. A channel that does not exist yet is not blocked. */
    fun blocked(appEnabled: Boolean, channelImportance: Int?): Boolean =
        !appEnabled || channelImportance == NotificationManagerCompat.IMPORTANCE_NONE

    /** Shown under the session button only when the session is on but Android hides the notification. */
    fun hint(sessionOn: Boolean, blocked: Boolean): String? =
        if (sessionOn && blocked) "Android is hiding this notification. Allow it in the app's notification settings." else null
}