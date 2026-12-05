package com.paulinotech.paulinodesktop

import java.nio.charset.StandardCharsets
import java.util.Base64

data class WorkspaceProfile(val id: String, val name: String, val appKeys: List<String>)

object WorkspaceCodec {
    private fun encodePart(value: String): String =
        Base64.getUrlEncoder().withoutPadding().encodeToString(value.toByteArray(StandardCharsets.UTF_8))

    private fun decodePart(value: String): String =
        String(Base64.getUrlDecoder().decode(value), StandardCharsets.UTF_8)

    fun encode(profiles: List<WorkspaceProfile>): String = profiles.joinToString("\n") { profile ->
        (listOf(profile.id, profile.name) + profile.appKeys)
            .joinToString("|", prefix = "${profile.appKeys.size}|") { encodePart(it) }
    }

    fun decode(encoded: String): List<WorkspaceProfile> =
        encoded.lineSequence().filter { it.isNotBlank() }.mapNotNull { line ->
            try {
                val parts = line.split("|")
                val count = parts[0].toInt()
                if (count < 0 || parts.size != count + 3) null
                else WorkspaceProfile(decodePart(parts[1]), decodePart(parts[2]), parts.drop(3).map(::decodePart))
            } catch (_: IllegalArgumentException) { null }
        }.toList()

    val defaults = listOf(
        WorkspaceProfile("security", "Security", emptyList()),
        WorkspaceProfile("development", "Development", emptyList()),
        WorkspaceProfile("productivity", "Productivity", emptyList())
    )
}

/**
 * Workspaces can contain both Android app keys and pinned Web App entries ("web:<shortcutId>").
 * Encoding them as prefixed strings keeps WorkspaceCodec 100% backward compatible.
 */
internal object WorkspaceItems {
    const val WEB_PREFIX = "web:"

    fun webKey(shortcutId: String): String = "$WEB_PREFIX$shortcutId"

    fun isWebKey(key: String): Boolean = key.startsWith(WEB_PREFIX) && key.length > WEB_PREFIX.length

    fun webId(key: String): String? = if (isWebKey(key)) key.removePrefix(WEB_PREFIX) else null
}
