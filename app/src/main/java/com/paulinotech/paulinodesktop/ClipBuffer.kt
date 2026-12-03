package com.paulinotech.paulinodesktop

internal class ClipBuffer(private val limit: Int = ResourceBudget.CLIP_LIMIT) {
    private val items = ArrayDeque<String>()

    fun add(text: String): List<String> {
        val clean = text.trim()
        if (clean.isEmpty()) return snapshot()
        items.remove(clean)
        items.addFirst(clean)
        while (items.size > limit) items.removeLast()
        return snapshot()
    }

    fun clear(): List<String> {
        items.clear()
        return emptyList()
    }

    fun snapshot(): List<String> = items.toList()
}
