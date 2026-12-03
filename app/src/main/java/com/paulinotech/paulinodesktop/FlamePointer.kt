package com.paulinotech.paulinodesktop

import android.content.Context
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.view.PointerIcon as AndroidPointerIcon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalContext
import kotlin.math.roundToInt

/**
 * A still mouse pointer: a light arrow with small black flames at the back.
 * Loaded once per density and cached. It is only visible while the pointer is
 * over Paulino Desktop, and it does not animate or track the pointer.
 */
object FlamePointer {
    private val lock = Any()
    private var source: Bitmap? = null
    private var cachedDpi: Int = -1
    private var cached: PointerIcon? = null

    fun icon(context: Context): PointerIcon {
        val dpi = context.resources.displayMetrics.densityDpi
        synchronized(lock) {
            val existing = cached
            if (existing != null && cachedDpi == dpi) return existing
            val bitmap = bitmapForDensity(context.resources)
            val compose = PointerIcon(
                AndroidPointerIcon.create(bitmap, hotspotX(bitmap.width), hotspotY(bitmap.height))
            )
            cachedDpi = dpi
            cached = compose
            return compose
        }
    }

    fun hotspotX(bitmapWidth: Int): Float =
        FlamePointerSpec.HOTSPOT_X * bitmapWidth / FlamePointerSpec.DESIGN_PX

    fun hotspotY(bitmapHeight: Int): Float =
        FlamePointerSpec.HOTSPOT_Y * bitmapHeight / FlamePointerSpec.DESIGN_PX

    internal fun bitmapForDensity(resources: Resources): Bitmap {
        val size = (FlamePointerSpec.SIZE_DP * resources.displayMetrics.density).roundToInt().coerceAtLeast(16)
        val src = source(resources)
        if (src.width == size && src.height == size) return src
        return Bitmap.createScaledBitmap(src, size, size, true)
    }

    private fun source(resources: Resources): Bitmap {
        source?.let { return it }
        val opts = BitmapFactory.Options().apply {
            inScaled = false
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val bmp = BitmapFactory.decodeResource(resources, R.drawable.pointer_flame, opts)
            ?: error("pointer_flame is missing")
        source = bmp
        return bmp
    }
}

/** Default mouse pointer over Paulino Desktop. Clickable controls can still set [PointerIcon.Hand]. */
@Composable
fun Modifier.desktopPointer(): Modifier {
    val context = LocalContext.current
    val dpi = context.resources.displayMetrics.densityDpi
    val icon = remember(dpi) { FlamePointer.icon(context) }
    return this.pointerHoverIcon(icon)
}
