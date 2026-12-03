package com.paulinotech.paulinodesktop

import android.os.UserManager

/**
 * API-level rules that would otherwise live only inside the activity, so they can be tested without a device.
 * Android 10 has no Activity.getDisplay(); getLauncherUserInfo exists only from Android 15.
 */
internal object PlatformGuards {
    /** The display this activity is on. [activityDisplayId] is used from API 30; below that, [windowManagerDisplayId] is. */
    fun displayId(sdk: Int, activityDisplayId: Int?, windowManagerDisplayId: Int): Int =
        if (sdk >= 30) activityDisplayId ?: 0 else windowManagerDisplayId

    /**
     * Work, Private, and Clone labels need [android.content.pm.LauncherApps.getLauncherUserInfo], which exists from API 35.
     * On API 29–34 [userType] is ignored even if a value is passed in, so a caller must not use that API on those versions.
     */
    fun profileLabel(sdk: Int, userType: String?, isCurrentUser: Boolean): String {
        if (sdk >= 35) when (userType) {
            UserManager.USER_TYPE_PROFILE_MANAGED -> return "Work"
            UserManager.USER_TYPE_PROFILE_PRIVATE -> return "Private"
            UserManager.USER_TYPE_PROFILE_CLONE -> return "Clone"
        }
        return if (isCurrentUser) "Personal" else "Profile"
    }
}