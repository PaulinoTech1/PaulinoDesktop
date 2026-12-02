package com.paulinotech.paulinodesktop

internal class ClipBuffer(private var limit: Int = 8) {
    private val items = ArrayDeque<String>()

    fun add(text: String): List<String> {
        val clean = text.trim()
        if (clean.isEmpty()) return snapshot()
        items.remove(clean)
        items.addFirst(clean)
        while (items.size > limit) items.removeLast()
        return snapshot()
    }

    /** A smaller limit drops the oldest entries. */
    fun resize(newLimit: Int): List<String> {
        limit = newLimit.coerceAtLeast(1)
        while (items.size > limit) items.removeLast()
        return snapshot()
    }

    fun snapshot(): List<String> = items.toList()
}
