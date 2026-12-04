package com.paulinotech.paulinodesktop

internal data class NanoChoice(val id: String, val label: String)

internal data class ParsedNano(val action: String, val target: String)

internal sealed class NanoCommand {
    data class LaunchApp(val id: String) : NanoCommand()
    data class LaunchWorkspace(val id: String) : NanoCommand()
    data class Pin(val id: String) : NanoCommand()
    data class Unpin(val id: String) : NanoCommand()
    data object Refresh : NanoCommand()
    data object ShowApps : NanoCommand()
    data object OpenWorkspaces : NanoCommand()
    data object OpenSettings : NanoCommand()
}

internal object NanoGate {
    fun shouldAsk(query: String, lexicalHits: Int): Boolean {
        val text = query.trim()
        if (text.length < 3) return false
        val words = text.split(Regex("\\s+")).count { it.isNotBlank() }
        return lexicalHits == 0 || words >= 3
    }
}

internal object NanoCatalog {
    fun selectApps(query: String, apps: List<NanoChoice>, pinned: Set<String>, limit: Int = 30): List<NanoChoice> {
        val words = query.lowercase().split(Regex("\\s+")).filter { it.length >= 3 }
        return apps.sortedWith(
            compareBy<NanoChoice> { it.id !in pinned }
                .thenBy { choice -> if (words.any { choice.label.lowercase().contains(it) }) 0 else 1 }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { it.label }
        ).take(limit)
    }
}

internal object NanoCommands {
    private val actionPattern = Regex(""""action"\s*:\s*"([^"]+)"""")
    private val targetPattern = Regex(""""(?:target|workspace|id)"\s*:\s*"([^"]*)"""")

    fun parse(raw: String): ParsedNano? {
        val action = actionPattern.find(raw)?.groupValues?.get(1)?.trim()?.lowercase()
        val target = targetPattern.find(raw)?.groupValues?.get(1)?.trim().orEmpty()
        if (action != null) return ParsedNano(action, target)
        if (target.isBlank() || target.equals("none", true) || target.equals("null", true)) return null
        return ParsedNano("launch_workspace", target)
    }

    fun resolve(parsed: ParsedNano, apps: List<NanoChoice>, workspaces: List<NanoChoice>): NanoCommand? {
        return when (parsed.action) {
            "none" -> null
            "refresh" -> NanoCommand.Refresh
            "show_apps", "catalog" -> NanoCommand.ShowApps
            "open_workspaces", "workspaces" -> NanoCommand.OpenWorkspaces
            "open_settings", "settings" -> NanoCommand.OpenSettings
            "launch_app", "open_app" -> match(parsed.target, apps)?.let(NanoCommand::LaunchApp)
            "launch_workspace", "workspace", "open_workspace" -> match(parsed.target, workspaces)?.let(NanoCommand::LaunchWorkspace)
            "pin" -> match(parsed.target, apps)?.let(NanoCommand::Pin)
            "unpin" -> match(parsed.target, apps)?.let(NanoCommand::Unpin)
            else -> null
        }
    }

    fun suggestedWorkspace(raw: String, workspaces: List<NanoChoice>): String? {
        val parsed = parse(raw) ?: return null
        if (parsed.action == "none") return null
        val token = parsed.target.ifBlank { return null }
        return match(token, workspaces)
    }

    fun match(target: String, choices: List<NanoChoice>): String? {
        val needle = target.trim()
        if (needle.isBlank() || needle.equals("none", true) || needle.equals("null", true)) return null
        choices.firstOrNull { it.id.equals(needle, true) }?.let { return it.id }
        val exact = choices.filter { it.label.equals(needle, true) }
        if (exact.size == 1) return exact.first().id
        val partial = choices.filter { choice ->
            choice.label.contains(needle, true) || needle.contains(choice.label, true)
        }
        return partial.singleOrNull()?.id
    }
}

internal object NanoPrompts {
    fun route(command: String, apps: List<NanoChoice>, workspaces: List<NanoChoice>): String = buildString {
        appendLine("Route this desktop command. Reply with one JSON object and no other text.")
        appendLine("""{"action":"launch_app|launch_workspace|pin|unpin|refresh|show_apps|open_workspaces|open_settings|none","target":"id or empty"}""")
        appendLine("Use an id from the lists. If nothing fits, use action none.")
        appendLine("Apps:")
        apps.forEach { appendLine("${it.id} ${it.label}") }
        appendLine("Workspaces:")
        workspaces.forEach { appendLine("${it.id} ${it.label}") }
        append("Command: ")
        append(command.trim().take(240))
    }

    fun suggest(workspaces: List<NanoChoice>, recent: List<String>): String = buildString {
        appendLine("Pick the one workspace the user is most likely to open next.")
        appendLine("""Reply with one JSON object: {"action":"launch_workspace","target":"id"} or {"action":"none","target":""}.""")
        appendLine("Workspaces:")
        workspaces.forEach { appendLine("${it.id} ${it.label}") }
        appendLine("Recently opened:")
        if (recent.isEmpty()) appendLine("none") else recent.take(8).forEach { appendLine(it) }
    }
}

internal data class WindowTile(val left: Int, val top: Int, val right: Int, val bottom: Int)

internal object AppLabels {
    fun packageHint(packageName: String): String {
        val parts = packageName.split('.').filter { it.isNotBlank() && it != "com" && it != "org" && it != "net" }
        return if (parts.size >= 2) parts.takeLast(2).joinToString(".") else packageName
    }

    /** Secondary line under an app name. Hidden unless a work profile or a duplicate label needs it. */
    fun rowDetail(showProfile: Boolean, profileLabel: String, packageName: String, duplicateLabel: Boolean): String? {
        val hint = if (duplicateLabel) packageHint(packageName) else null
        return when {
            showProfile && hint != null -> "$profileLabel · $hint"
            showProfile -> profileLabel
            else -> hint
        }
    }
}

internal object WindowLayout {
    fun tiles(left: Int, top: Int, right: Int, bottom: Int, count: Int): List<WindowTile> {
        if (count <= 0 || right <= left || bottom <= top) return emptyList()
        val margin = 24
        val gap = 16
        val innerLeft = left + margin
        val innerTop = top + margin
        val innerRight = (right - margin).coerceAtLeast(innerLeft + 1)
        val innerBottom = (bottom - margin).coerceAtLeast(innerTop + 1)
        if (count == 1) return listOf(WindowTile(innerLeft, innerTop, innerRight, innerBottom))
        val columns = 2
        val rows = (count + 1) / 2
        val width = innerRight - innerLeft
        val height = innerBottom - innerTop
        val cellWidth = ((width - gap * (columns - 1)) / columns).coerceAtLeast(1)
        val cellHeight = ((height - gap * (rows - 1)) / rows).coerceAtLeast(1)
        return List(count) { index ->
            val column = index % columns
            val row = index / columns
            val x = innerLeft + column * (cellWidth + gap)
            val y = innerTop + row * (cellHeight + gap)
            WindowTile(x, y, x + cellWidth, y + cellHeight)
        }
    }

    fun centered(left: Int, top: Int, right: Int, bottom: Int): WindowTile {
        val width = ((right - left) * 0.72f).toInt().coerceAtLeast(1)
        val height = ((bottom - top) * 0.72f).toInt().coerceAtLeast(1)
        val x = left + ((right - left) - width) / 2
        val y = top + ((bottom - top) - height) / 2
        return WindowTile(x, y, x + width, y + height)
    }

    fun leftHalf(left: Int, top: Int, right: Int, bottom: Int): WindowTile {
        val margin = 20
        val gap = 12
        val innerLeft = left + margin
        val innerTop = top + margin
        val innerRight = (right - margin).coerceAtLeast(innerLeft + 2)
        val innerBottom = (bottom - margin).coerceAtLeast(innerTop + 1)
        val halfWidth = ((innerRight - innerLeft - gap) / 2).coerceAtLeast(1)
        return WindowTile(innerLeft, innerTop, innerLeft + halfWidth, innerBottom)
    }

    fun rightHalf(left: Int, top: Int, right: Int, bottom: Int): WindowTile {
        val margin = 20
        val gap = 12
        val innerLeft = left + margin
        val innerTop = top + margin
        val innerRight = (right - margin).coerceAtLeast(innerLeft + 2)
        val innerBottom = (bottom - margin).coerceAtLeast(innerTop + 1)
        val halfWidth = ((innerRight - innerLeft - gap) / 2).coerceAtLeast(1)
        val startX = (innerRight - halfWidth).coerceAtLeast(innerLeft)
        return WindowTile(startX, innerTop, innerRight, innerBottom)
    }
}
