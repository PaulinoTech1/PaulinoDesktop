package com.paulinotech.paulinodesktop

object AppSearch {
    fun <T> filter(
        items: List<T>,
        query: String,
        label: (T) -> String,
        packageName: (T) -> String,
        favorite: (T) -> Boolean = { false }
    ): List<T> {
        val needle = query.trim()
        if (needle.isEmpty()) return items
        return items.asSequence()
            .mapNotNull { item -> rank(label(item), packageName(item), needle, favorite(item))?.let { it to item } }
            .sortedWith(compareBy<Pair<Int, T>> { it.first }.thenBy(String.CASE_INSENSITIVE_ORDER) { label(it.second) })
            .map { it.second }
            .toList()
    }

    private fun rank(label: String, packageName: String, needle: String, favorite: Boolean): Int? {
        val starts = label.startsWith(needle, ignoreCase = true)
        val contains = label.contains(needle, ignoreCase = true)
        val inPackage = packageName.contains(needle, ignoreCase = true)
        val fuzzy = !starts && !contains && fuzzyLabel(label, needle)
        if (!starts && !contains && !inPackage && !fuzzy) return null
        return when {
            favorite && starts -> 0
            starts -> 1
            favorite && contains -> 2
            contains -> 3
            favorite && inPackage -> 4
            inPackage -> 5
            favorite && fuzzy -> 6
            fuzzy -> 7
            else -> null
        }
    }

    private fun fuzzyLabel(label: String, needle: String): Boolean {
        if (needle.length < 4) return false
        val parts = label.split(' ', '-', '_', '.').filter { it.isNotEmpty() }
        return parts.any { withinOneEdit(it, needle) } || withinOneEdit(label, needle)
    }

    private fun withinOneEdit(source: String, needle: String): Boolean {
        val left = source.lowercase()
        val right = needle.lowercase()
        if (kotlin.math.abs(left.length - right.length) > 1) return false
        var i = 0
        var j = 0
        var edits = 0
        while (i < left.length && j < right.length) {
            if (left[i] == right[j]) {
                i++
                j++
            } else {
                if (++edits > 1) return false
                when {
                    left.length > right.length -> i++
                    right.length > left.length -> j++
                    else -> {
                        i++
                        j++
                    }
                }
            }
        }
        return edits + (left.length - i) + (right.length - j) <= 1
    }
}
