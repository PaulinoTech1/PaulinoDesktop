package com.paulinotech.paulinodesktop

object CatalogOrder {
    fun arrange(alphabeticalKeys: List<String>, favorites: List<String>, recents: List<String>): List<String> {
        val available = alphabeticalKeys.toSet()
        val favoriteKeys = favorites.filter { it in available }
        val favoriteSet = favoriteKeys.toSet()
        val recentKeys = recents.filter { it in available && it !in favoriteSet }
        val placed = favoriteSet + recentKeys
        return favoriteKeys + recentKeys + alphabeticalKeys.filter { it !in placed }
    }
}

object ProfileLabels {
    fun fromBadge(badged: String): String {
        val inside = badged.substringAfter('(', "").substringBefore(')', "").trim()
        return when {
            inside.contains("work", ignoreCase = true) -> "Work"
            inside.contains("private", ignoreCase = true) -> "Private"
            inside.isNotEmpty() -> inside
            else -> "Profile"
        }
    }
}
