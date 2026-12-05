package com.paulinotech.paulinodesktop

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.map

private val Context.onboardingStore by preferencesDataStore(name = "onboarding")
private val accessOfferedKey = stringPreferencesKey("notification_access_offered")
private val setupDismissedKey = stringPreferencesKey("setup_guide_dismissed")

/** One-time first-run prompts. Each is shown at most once; Settings stays the place to change things later. */
internal class OnboardingRepository(private val context: Context) {
    val accessOffered = context.onboardingStore.data.map { it[accessOfferedKey] == "true" }
    val setupDismissed = context.onboardingStore.data.map { it[setupDismissedKey] == "true" }

    suspend fun markAccessOffered() {
        context.onboardingStore.edit { it[accessOfferedKey] = "true" }
    }

    suspend fun markSetupDismissed() {
        context.onboardingStore.edit { it[setupDismissedKey] = "true" }
    }
}

internal object Onboarding {
    /** Offer notification access once, and never when Android already allows it. Nothing is turned on by the offer. */
    fun shouldOfferAccess(offered: Boolean, granted: Boolean): Boolean = !offered && !granted

    const val ACCESS_TITLE = "Show notifications on the desktop?"
    const val ACCESS_BODY = "Paulino Desktop can list your phone's notifications in the top bar and open them from there. Message text stays off that bar, and one-time codes in a title are hidden. Android keeps this off until you allow it. You can change it any time in Settings."
    const val ACCESS_ACCEPT = "Open Android settings"
    const val ACCESS_LATER = "Not now"
}