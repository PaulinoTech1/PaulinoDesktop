package com.paulinotech.paulinodesktop

import androidx.compose.ui.graphics.ImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext

/** A least-recently-used map that holds at most [maxWeight] in total. One item heavier than that is not kept. */
internal class BoundedLru<K : Any, V : Any>(private val maxWeight: Long, private val weigh: (V) -> Long) {
    private val map = LinkedHashMap<K, V>(16, 0.75f, true)
    private var weight = 0L

    @Synchronized fun get(key: K): V? = map[key]

    @Synchronized fun put(key: K, value: V) {
        map.remove(key)?.let { weight -= weigh(it) }
        val added = weigh(value)
        if (added > maxWeight) return
        map[key] = value
        weight += added
        val oldest = map.entries.iterator()
        while (weight > maxWeight && oldest.hasNext()) {
            val entry = oldest.next()
            weight -= weigh(entry.value)
            oldest.remove()
        }
    }

    @Synchronized fun clear() {
        map.clear()
        weight = 0L
    }

    @Synchronized fun size(): Int = map.size

    @Synchronized fun totalWeight(): Long = weight

    @Synchronized fun keysOldestFirst(): List<K> = map.keys.toList()
}

/** Remembers app labels by package so each one is looked up once, not on every notification. */
internal class LabelCache(maxEntries: Int, private val load: (String) -> String) {
    private val labels = BoundedLru<String, String>(maxEntries.toLong()) { 1L }

    fun get(packageName: String): String =
        labels.get(packageName) ?: load(packageName).also { labels.put(packageName, it) }

    fun clear() = labels.clear()
}

/** Delays an action and drops earlier ones, so a burst of triggers runs only the last. */
internal class Debouncer(
    private val delayMs: Long,
    private val schedule: (Long, Runnable) -> Unit,
    private val unschedule: (Runnable) -> Unit
) {
    private var pending: Runnable? = null

    fun trigger(action: () -> Unit) {
        cancel()
        val task = Runnable {
            pending = null
            action()
        }
        pending = task
        schedule(delayMs, task)
    }

    fun cancel() {
        pending?.let(unschedule)
        pending = null
    }
}

/**
 * Launcher icons are decoded when a row first shows, off the main thread, and kept in a bounded cache.
 * The catalog itself holds no bitmaps, so memory use no longer grows with the number of installed apps.
 */
internal class IconLoader(private val decode: (LaunchableApp) -> ImageBitmap?) {
    private val cache = BoundedLru<String, ImageBitmap>(MAX_BYTES) { it.width.toLong() * it.height * 4L }
    private val gate = Semaphore(2)

    fun peek(app: LaunchableApp): ImageBitmap? = cache.get(keyOf(app))

    suspend fun load(app: LaunchableApp): ImageBitmap? {
        val key = keyOf(app)
        cache.get(key)?.let { return it }
        return gate.withPermit {
            cache.get(key) ?: withContext(Dispatchers.IO) { decode(app) }?.also { cache.put(key, it) }
        }
    }

    private fun keyOf(app: LaunchableApp) = "${app.key}@${app.iconStamp}"

    companion object {
        /** About 100 icons at the 144 px cap. */
        const val MAX_BYTES = 8L * 1024 * 1024
    }
}

internal object IconSource {
    @Volatile var loader: IconLoader? = null
}