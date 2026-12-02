package com.paulinotech.paulinodesktop

import android.app.ActivityManager
import android.content.Context
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.StatFs
import android.util.DisplayMetrics
import java.util.Locale

internal data class DisplayLine(val id: Int, val name: String, val widthPx: Int, val heightPx: Int, val densityDpi: Int, val current: Boolean)

/** What this device reports about itself. It is read locally on demand and never stored or sent. */
internal data class HardwareSnapshot(
    val manufacturer: String,
    val brand: String,
    val model: String,
    val device: String,
    val androidRelease: String,
    val sdkInt: Int,
    val socManufacturer: String?,
    val socModel: String?,
    val totalRamBytes: Long,
    val availableRamBytes: Long,
    val lowMemory: Boolean,
    val lowMemoryThresholdBytes: Long,
    val lowRamDevice: Boolean,
    val cpuCores: Int,
    val heapLimitBytes: Long,
    val storageFreeBytes: Long,
    val storageTotalBytes: Long,
    val displays: List<DisplayLine>
) {
    val specs: TierSpecs get() = TierSpecs(totalRamBytes, lowRamDevice, cpuCores)
}

internal object HardwareReader {
    fun read(context: Context, currentDisplayId: Int): HardwareSnapshot {
        val memory = ActivityManager.MemoryInfo()
        val activityManager = context.getSystemService(ActivityManager::class.java)
        try {
            activityManager?.getMemoryInfo(memory)
        } catch (_: RuntimeException) {
            // The fields stay at zero and show as unknown.
        }
        val storage = try {
            val stats = StatFs(context.filesDir.path)
            stats.availableBytes to stats.totalBytes
        } catch (_: RuntimeException) {
            0L to 0L
        }
        val displays = try {
            context.getSystemService(DisplayManager::class.java)?.displays.orEmpty().map { display ->
                val metrics = DisplayMetrics()
                @Suppress("DEPRECATION")
                display.getRealMetrics(metrics)
                DisplayLine(display.displayId, display.name ?: "", metrics.widthPixels, metrics.heightPixels, metrics.densityDpi, display.displayId == currentDisplayId)
            }
        } catch (_: RuntimeException) {
            emptyList()
        }
        val soc = Build.VERSION.SDK_INT >= 31
        return HardwareSnapshot(
            manufacturer = Build.MANUFACTURER.orEmpty(),
            brand = Build.BRAND.orEmpty(),
            model = Build.MODEL.orEmpty(),
            device = Build.DEVICE.orEmpty(),
            androidRelease = Build.VERSION.RELEASE.orEmpty(),
            sdkInt = Build.VERSION.SDK_INT,
            socManufacturer = if (soc) Build.SOC_MANUFACTURER else null,
            socModel = if (soc) Build.SOC_MODEL else null,
            totalRamBytes = memory.totalMem,
            availableRamBytes = memory.availMem,
            lowMemory = memory.lowMemory,
            lowMemoryThresholdBytes = memory.threshold,
            lowRamDevice = activityManager?.isLowRamDevice ?: false,
            cpuCores = Runtime.getRuntime().availableProcessors(),
            heapLimitBytes = Runtime.getRuntime().maxMemory(),
            storageFreeBytes = storage.first,
            storageTotalBytes = storage.second,
            displays = displays
        )
    }

    /** Cheap read of only the specs the tiers use. */
    fun readSpecs(context: Context): TierSpecs {
        val activityManager = context.getSystemService(ActivityManager::class.java)
        val memory = ActivityManager.MemoryInfo()
        try {
            activityManager?.getMemoryInfo(memory)
        } catch (_: RuntimeException) {
            // Total RAM stays zero and the tier falls back to Moderate.
        }
        return TierSpecs(memory.totalMem, activityManager?.isLowRamDevice ?: false, Runtime.getRuntime().availableProcessors())
    }
}

/** Pure formatting for the "This device" section of Settings. */
internal object HardwareFormat {
    fun bytes(value: Long): String {
        if (value <= 0L) return "unknown"
        val mb = value / (1024.0 * 1024.0)
        return if (mb < 1024.0) String.format(Locale.US, "%.0f MiB", mb) else String.format(Locale.US, "%.1f GiB", mb / 1024.0)
    }

    fun identity(snapshot: HardwareSnapshot): String {
        val maker = snapshot.manufacturer.trim()
        val model = snapshot.model.trim()
        val name = when {
            model.isEmpty() -> maker.ifEmpty { "Unknown device" }
            maker.isEmpty() || model.startsWith(maker, ignoreCase = true) -> model
            else -> "$maker $model"
        }
        val code = snapshot.device.trim()
        return if (code.isEmpty() || code.equals(model, ignoreCase = true)) name else "$name ($code)"
    }

    fun chip(snapshot: HardwareSnapshot): String? {
        val maker = snapshot.socManufacturer?.trim().orEmpty()
        val model = snapshot.socModel?.trim().orEmpty()
        val text = listOf(maker, model).filter { it.isNotEmpty() && !it.equals("unknown", ignoreCase = true) }.joinToString(" ")
        return text.ifEmpty { null }
    }

    fun display(line: DisplayLine): String {
        val role = if (line.current) " (this window)" else ""
        return "Display ${line.id}$role: ${line.widthPx} x ${line.heightPx} px, ${line.densityDpi} dpi"
    }

    /** Label and value pairs, in the order Settings shows them. */
    fun lines(snapshot: HardwareSnapshot): List<Pair<String, String>> = buildList {
        add("Phone" to identity(snapshot))
        add("Brand" to snapshot.brand.ifEmpty { "unknown" })
        add("Android" to "${snapshot.androidRelease.ifEmpty { "unknown" }} (API ${snapshot.sdkInt})")
        chip(snapshot)?.let { add("Chip" to it) }
        val memory = "${bytes(snapshot.availableRamBytes)} free of ${bytes(snapshot.totalRamBytes)}"
        add("Memory" to if (snapshot.lowMemory) "$memory, low (threshold ${bytes(snapshot.lowMemoryThresholdBytes)})" else memory)
        add("Low-RAM device" to if (snapshot.lowRamDevice) "yes" else "no")
        add("CPU cores" to snapshot.cpuCores.toString())
        add("App heap limit" to bytes(snapshot.heapLimitBytes))
        add("Storage" to "${bytes(snapshot.storageFreeBytes)} free of ${bytes(snapshot.storageTotalBytes)}")
        if (snapshot.displays.isEmpty()) add("Displays" to "unknown") else snapshot.displays.forEach { add("Display" to display(it)) }
    }
}