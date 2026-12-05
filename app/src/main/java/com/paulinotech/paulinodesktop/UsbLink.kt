package com.paulinotech.paulinodesktop

import android.content.Intent
import android.os.SystemClock

/**
 * What the phone itself reports about the USB cable, from the sticky
 * `android.hardware.usb.action.USB_STATE` broadcast.
 *
 * The tunnel on [TUNNEL_PORT] is the same loopback port PhoneBox opens with `adb reverse`
 * (https://github.com/ersinkoc/phonebox, MIT). The port is reachable by every app on the phone,
 * so the key that authenticates it is handed to the computer only through [UsbKeyProvider].
 */
internal data class UsbCable(
    val connected: Boolean = false,
    val configured: Boolean = false,
    val adb: Boolean = false,
    val hostConnected: Boolean = false,
)

internal object UsbLink {
    const val ACTION_USB_STATE = "android.hardware.usb.action.USB_STATE"
    const val TUNNEL_HOST = "127.0.0.1"
    const val TUNNEL_PORT = 8765

    fun read(intent: Intent?): UsbCable {
        if (intent == null) return UsbCable()
        return UsbCable(
            connected = intent.getBooleanExtra("connected", false),
            configured = intent.getBooleanExtra("configured", false),
            adb = intent.getBooleanExtra("adb", false),
            hostConnected = intent.getBooleanExtra("host_connected", false),
        )
    }

    /** A reverse tunnel can exist only while the adb USB function is up. */
    fun worthProbing(cable: UsbCable): Boolean = cable.adb && (cable.connected || cable.configured)

    /** Same flag words PhoneBox sends with its battery report. */
    fun report(cable: UsbCable): String = buildList {
        if (cable.connected) add("connected")
        if (cable.configured) add("configured")
        if (cable.adb) add("adb")
        if (cable.hostConnected) add("host")
    }.joinToString(",")

    fun headline(cable: UsbCable): String = when {
        cable.hostConnected && !cable.connected && !cable.configured -> "USB host"
        !cable.connected && !cable.configured -> "No USB cable"
        cable.connected && !cable.configured -> "Charging only"
        cable.adb -> "USB data with debugging"
        else -> "USB data"
    }

    fun detail(cable: UsbCable, tunnel: UsbProbe.Result?, checking: Boolean): String = when {
        cable.hostConnected && !cable.connected && !cable.configured ->
            "This phone is a USB host. Plugging it into a computer is what opens the tunnel."
        cable.connected && !cable.configured ->
            "The phone is charging but has no USB data connection: the cable or the port only carries power. Try another cable or port."
        (cable.connected || cable.configured) && !cable.adb ->
            "USB data is connected, but USB debugging is off. Turn it on in Developer options to open a tunnel to a computer."
        !worthProbing(cable) -> "No USB cable is connected."
        checking && tunnel == null -> "USB debugging is on. Checking the computer tunnel on port $TUNNEL_PORT."
        tunnel == null || tunnel == UsbProbe.Result.REFUSED ->
            "USB debugging is on. No computer is listening on $TUNNEL_HOST:$TUNNEL_PORT."
        tunnel == UsbProbe.Result.OPEN ->
            "Port $TUNNEL_PORT is open on this phone, but no computer certificate is saved. That is not treated as the computer."
        tunnel == UsbProbe.Result.STALLED ->
            "Port $TUNNEL_PORT accepted the USB tunnel and then stayed silent. The cable may be unplugged while adb still holds the port."
        else -> "The USB tunnel on port $TUNNEL_PORT answered with the saved certificate."
    }

    /** One line for the desktop. Null when no cable is plugged in, so an idle phone stays quiet. */
    fun shellLine(cable: UsbCable, tunnel: UsbProbe.Result?, checking: Boolean): String? = when {
        cable.hostConnected && !cable.connected && !cable.configured -> "USB host"
        !cable.connected && !cable.configured -> null
        cable.connected && !cable.configured -> "USB charging only"
        (cable.connected || cable.configured) && !cable.adb -> "USB data, debugging off"
        checking && tunnel == null -> "USB checking tunnel on port $TUNNEL_PORT"
        tunnel == UsbProbe.Result.REACHABLE -> "USB tunnel on port $TUNNEL_PORT"
        tunnel == UsbProbe.Result.OPEN -> "USB port open, certificate not saved"
        tunnel == UsbProbe.Result.STALLED -> "USB tunnel stalled"
        else -> "USB debugging, no tunnel"
    }
}

/**
 * Remembers the last USB probe so a working tunnel is not probed on every broadcast, and a stalled
 * one is not waited on again immediately. Uses elapsed time: a wall clock set backwards must not
 * stretch the wait.
 *
 * Adapted from PhoneBox `UsbHealth`.
 */
internal class UsbHealth(
    private val okForMs: Long = 10_000,
    private val downForMs: Long = 15_000,
    private val clock: () -> Long = { SystemClock.elapsedRealtime() },
) {
    private var okUntil = 0L
    private var downUntil = 0L

    /** true: use the last success; false: skip the tunnel; null: probe first. */
    @Synchronized fun decide(): Boolean? {
        val now = clock()
        return when {
            now < okUntil -> true
            now < downUntil -> false
            else -> null
        }
    }

    @Synchronized fun ok() {
        okUntil = clock() + okForMs
        downUntil = 0
    }

    @Synchronized fun down() {
        downUntil = clock() + downForMs
        okUntil = 0
    }

    /** A request over USB failed: the next one probes again. */
    @Synchronized fun unsure() {
        okUntil = 0
    }

    @Synchronized fun reset() {
        okUntil = 0
        downUntil = 0
    }
}
