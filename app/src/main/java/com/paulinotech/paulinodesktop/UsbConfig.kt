package com.paulinotech.paulinodesktop

import android.content.Context

/**
 * The one USB tunnel configuration. Settings, Help, the desktop status line, and the adb
 * commands all read this, then [problems] checks it against the manifest.
 *
 * The port and the adb reverse direction match PhoneBox: the phone connects to itself on
 * [UsbLink.TUNNEL_PORT], and the computer forwards that port over the cable.
 */
internal data class UsbDeclaration(
    val authority: String,
    val exported: Boolean,
    val readPermission: String,
    val writePermission: String,
    val providerName: String,
    val hasInternet: Boolean,
)

internal object UsbConfig {
    const val APPLICATION_ID = "com.paulinotech.paulinodesktop"
    const val AUTHORITY = "$APPLICATION_ID.usb"
    const val KEY_PATH = "/key"
    const val PIN_PATH = "/pin"
    const val PERMISSION = "android.permission.DUMP"
    const val PROVIDER = ".UsbKeyProvider"
    const val MISSING_PROVIDER = "The USB key provider is not installed. Reinstall Paulino Desktop."

    fun keyUri(): String = "content://$AUTHORITY$KEY_PATH"
    fun pinUri(): String = "content://$AUTHORITY$PIN_PATH"

    fun reverseCommand(): String = "adb reverse tcp:${UsbLink.TUNNEL_PORT} tcp:${UsbLink.TUNNEL_PORT}"
    fun queryCommand(): String = "adb shell content query --uri ${keyUri()}"
    fun insertCommand(pin: String): String = "adb shell content insert --uri ${pinUri()} --bind fp:s:$pin"

    fun summary(): String =
        "A computer opens this with ${reverseCommand()}. The key is readable only by adb, not by other apps on the phone."

    fun helpLines(): List<String> = listOf(
        "Plug in a data cable and turn on USB debugging. The desktop and Settings show whether the cable is charge-only, data, or a live tunnel on port ${UsbLink.TUNNEL_PORT}.",
        "The computer opens the tunnel with ${reverseCommand()}.",
        "Only adb can read the key: ${queryCommand()}",
    )

    /** Empty when [declared] matches this configuration. */
    fun problems(declared: UsbDeclaration): List<String> {
        val problems = mutableListOf<String>()
        if (UsbLink.TUNNEL_HOST != "127.0.0.1") problems += "Tunnel host is ${UsbLink.TUNNEL_HOST}, expected 127.0.0.1."
        if (UsbLink.TUNNEL_PORT != 8765) problems += "Tunnel port is ${UsbLink.TUNNEL_PORT}, expected 8765."
        if (declared.authority != AUTHORITY) problems += "Authority is ${declared.authority}, expected $AUTHORITY."
        if (!declared.exported) problems += "The USB provider is not exported, so adb cannot read the key."
        if (declared.readPermission != PERMISSION) problems += "Read permission is ${declared.readPermission}, expected $PERMISSION."
        if (declared.writePermission != PERMISSION) problems += "Write permission is ${declared.writePermission}, expected $PERMISSION."
        val name = declared.providerName
        if (name != PROVIDER && name != "$APPLICATION_ID.UsbKeyProvider") {
            problems += "Provider is $name, expected $PROVIDER."
        }
        if (!declared.hasInternet) problems += "INTERNET is missing, so the phone cannot probe the tunnel."
        if (!keyUri().startsWith("content://$AUTHORITY/")) problems += "Key URI does not use $AUTHORITY."
        if (KEY_PATH == PIN_PATH) problems += "The key and the pin use the same path."
        return problems
    }

    fun declarationFromManifest(xml: String): UsbDeclaration {
        val block = Regex("""<provider\b[^>]*android:name="(?:\.UsbKeyProvider|$APPLICATION_ID\.UsbKeyProvider)"[^>]*>""")
            .find(xml)?.value
            ?: error("AndroidManifest.xml has no UsbKeyProvider")
        fun attr(name: String): String =
            Regex("""android:$name="([^"]*)"""").find(block)?.groupValues?.get(1).orEmpty()
        return UsbDeclaration(
            authority = attr("authorities"),
            exported = attr("exported") == "true",
            readPermission = attr("readPermission"),
            writePermission = attr("writePermission"),
            providerName = attr("name"),
            hasInternet = xml.contains("android.permission.INTERNET"),
        )
    }

    fun providerInstalled(context: Context): Boolean {
        val info = context.packageManager.resolveContentProvider(AUTHORITY, 0) ?: return false
        return info.authority == AUTHORITY
    }
}
