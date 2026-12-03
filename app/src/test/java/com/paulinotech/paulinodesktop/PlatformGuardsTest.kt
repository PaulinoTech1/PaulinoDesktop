package com.paulinotech.paulinodesktop

import android.os.UserManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlatformGuardsTest {
    @Test fun android10UsesTheWindowManagerDisplayAndIgnoresActivityDisplay() {
        assertEquals(4, PlatformGuards.displayId(29, activityDisplayId = 7, windowManagerDisplayId = 4))
        assertEquals(0, PlatformGuards.displayId(29, activityDisplayId = 0, windowManagerDisplayId = 0))
    }

    @Test fun android11AndLaterUseTheActivityDisplay() {
        assertEquals(7, PlatformGuards.displayId(30, activityDisplayId = 7, windowManagerDisplayId = 4))
        assertEquals(6, PlatformGuards.displayId(35, activityDisplayId = 6, windowManagerDisplayId = 0))
        // If getDisplay() is missing, the default display is the fallback, not the window manager value.
        assertEquals(0, PlatformGuards.displayId(30, activityDisplayId = null, windowManagerDisplayId = 4))
    }

    @Test fun android14NeverAppliesWorkPrivateOrCloneLabels() {
        // getLauncherUserInfo does not exist on API 34, so a type must not change the label.
        assertEquals("Personal", PlatformGuards.profileLabel(34, UserManager.USER_TYPE_PROFILE_MANAGED, isCurrentUser = true))
        assertEquals("Profile", PlatformGuards.profileLabel(34, UserManager.USER_TYPE_PROFILE_MANAGED, isCurrentUser = false))
        assertEquals("Personal", PlatformGuards.profileLabel(29, UserManager.USER_TYPE_PROFILE_PRIVATE, isCurrentUser = true))
        assertEquals("Profile", PlatformGuards.profileLabel(29, null, isCurrentUser = false))
    }

    @Test fun android15UsesWorkPrivateAndCloneLabels() {
        assertEquals("Work", PlatformGuards.profileLabel(35, UserManager.USER_TYPE_PROFILE_MANAGED, isCurrentUser = false))
        assertEquals("Private", PlatformGuards.profileLabel(35, UserManager.USER_TYPE_PROFILE_PRIVATE, isCurrentUser = false))
        assertEquals("Clone", PlatformGuards.profileLabel(35, UserManager.USER_TYPE_PROFILE_CLONE, isCurrentUser = false))
        assertEquals("Personal", PlatformGuards.profileLabel(35, null, isCurrentUser = true))
        assertEquals("Profile", PlatformGuards.profileLabel(35, "unknown", isCurrentUser = false))
    }
}