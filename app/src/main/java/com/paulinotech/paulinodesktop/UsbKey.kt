package com.paulinotech.paulinodesktop

import android.annotation.SuppressLint
import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import java.security.SecureRandom
import java.util.Base64

/**
 * The key this app would send on the USB tunnel. `adb reverse` opens 127.0.0.1:8765 to every app
 * on the phone, so a computer-side port should answer only requests that carry this key.
 *
 * The computer reads it with
 * `adb shell content query --uri content://com.paulinotech.paulinodesktop.usb/key`
 * and writes its certificate fingerprint with
 * `adb shell content insert --uri content://com.paulinotech.paulinodesktop.usb/pin --bind fp:s:<64 hex chars>`.
 *
 * Adapted from PhoneBox `UsbKey` (https://github.com/ersinkoc/phonebox, MIT).
 */
internal object UsbKeyPolicy {
    private val PIN_FORMAT = Regex("^[0-9a-f]{64}$")

    fun isPin(pin: String): Boolean = PIN_FORMAT.matches(pin)

    /** A different certificate cannot overwrite one that is already saved. Clearing it is a separate step. */
    fun canStore(existing: String?, incoming: String): Boolean {
        if (!isPin(incoming)) return false
        return existing == null || existing == incoming
    }

    fun generate(random: ByteArray = ByteArray(32).also { SecureRandom().nextBytes(it) }): String {
        require(random.size == 32) { "USB key must be 32 bytes" }
        return Base64.getUrlEncoder().withoutPadding().encodeToString(random)
    }
}

internal object UsbKey {
    private const val PREFS = "usb"
    private const val KEY = "key"
    private const val PIN = "pin"
    @Volatile private var cached: String? = null
    @Volatile private var cachedPin: String? = null

    fun hasPin(context: Context): Boolean = pin(context) != null

    /** The computer's certificate fingerprint, or null until it has been written over adb. */
    fun pin(context: Context): String? {
        cachedPin?.let { return it }
        val stored = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(PIN, null)
            ?.takeIf(UsbKeyPolicy::isPin)
        cachedPin = stored
        return stored
    }

    @SuppressLint("ApplySharedPref")
    fun setPin(context: Context, pin: String): Boolean {
        if (!UsbKeyPolicy.isPin(pin)) return false
        synchronized(this) {
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val existing = prefs.getString(PIN, null)?.takeIf(UsbKeyPolicy::isPin)
            if (!UsbKeyPolicy.canStore(existing, pin)) return false
            prefs.edit().putString(PIN, pin).commit()
            cachedPin = pin
        }
        return true
    }

    @SuppressLint("ApplySharedPref")
    fun clearPin(context: Context) {
        synchronized(this) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(PIN).commit()
            cachedPin = null
        }
    }

    // commit, not apply: adb may read the key from a process that ends immediately after this write.
    @SuppressLint("ApplySharedPref")
    fun get(context: Context): String {
        cached?.let { return it }
        synchronized(this) {
            cached?.let { return it }
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val key = prefs.getString(KEY, null)?.takeIf { it.length >= 32 } ?: UsbKeyPolicy.generate().also { made ->
                prefs.edit().putString(KEY, made).commit()
            }
            cached = key
            return key
        }
    }
}

/**
 * Hands [UsbKey] to adb. The manifest guards both operations with [android.permission.DUMP], which
 * the adb shell holds and no installed app can be granted. `call()` is not used: Android does not
 * check a provider's permissions for it.
 */
class UsbKeyProvider : ContentProvider() {
    override fun onCreate(): Boolean = true

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?,
    ): Cursor? {
        if (uri.path != "/key") return null
        val ctx = context ?: return null
        return MatrixCursor(arrayOf("key")).apply { addRow(arrayOf<Any>(UsbKey.get(ctx))) }
    }

    override fun getType(uri: Uri): String? = null

    override fun insert(uri: Uri, values: ContentValues?): Uri? {
        if (uri.path != "/pin") return null
        val ctx = context ?: return null
        val pin = values?.getAsString("fp") ?: return null
        return if (UsbKey.setPin(ctx, pin)) uri else null
    }

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0

    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int = 0
}
