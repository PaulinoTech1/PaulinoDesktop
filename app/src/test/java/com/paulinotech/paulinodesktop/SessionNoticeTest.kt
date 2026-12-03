package com.paulinotech.paulinodesktop

import androidx.core.app.NotificationManagerCompat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionNoticeTest {
    @Test fun channelTurnedOffIsBlockedEvenWhenTheAppIsAllowed() {
        assertTrue(SessionNotice.blocked(appEnabled = true, channelImportance = NotificationManagerCompat.IMPORTANCE_NONE))
    }

    @Test fun appNotificationsOffIsBlockedWhateverTheChannelSays() {
        assertTrue(SessionNotice.blocked(appEnabled = false, channelImportance = NotificationManagerCompat.IMPORTANCE_LOW))
        assertTrue(SessionNotice.blocked(appEnabled = false, channelImportance = null))
    }

    @Test fun allowedChannelOrOneNotMadeYetIsNotBlocked() {
        assertFalse(SessionNotice.blocked(appEnabled = true, channelImportance = NotificationManagerCompat.IMPORTANCE_LOW))
        assertFalse(SessionNotice.blocked(appEnabled = true, channelImportance = null))
    }

    @Test fun hintShowsOnlyWhenTheSessionIsOnAndBlocked() {
        assertNull(SessionNotice.hint(sessionOn = false, blocked = true))
        assertNull(SessionNotice.hint(sessionOn = true, blocked = false))
        assertEquals(
            "Android is hiding this notification. Allow it in the app's notification settings.",
            SessionNotice.hint(sessionOn = true, blocked = true)
        )
    }

    @Test fun clearingTheClipboardListEmptiesItAndKeepsWorking() {
        val buffer = ClipBuffer()
        buffer.add("one")
        buffer.add("two")
        assertTrue(buffer.clear().isEmpty())
        assertTrue(buffer.snapshot().isEmpty())
        assertEquals(listOf("three"), buffer.add("three"))
    }
}