package com.paulinotech.paulinodesktop

/**
 * The desktop background drawn inside this app's own window. It is never written to Android: there is no WallpaperManager
 * call and no permission, so the Pixel's home and lock screen wallpaper stay exactly as they are.
 */
enum class DesktopWallpaper(val label: String) {
    AUBERGINE("Aubergine"), DUSK("Dusk"), OCEAN("Ocean"), GRAPHITE("Graphite");

    companion object {
        fun parse(value: String?): DesktopWallpaper = entries.firstOrNull { it.name == value } ?: AUBERGINE
    }
}

/** Colors as 0xRRGGBB. A still gradient plus two soft circles, drawn once per size change like the original background. */
internal data class WallpaperPalette(val gradient: List<Int>, val glowTop: Int, val glowBottom: Int)

internal object WallpaperPalettes {
    fun of(wallpaper: DesktopWallpaper, dark: Boolean): WallpaperPalette = when (wallpaper) {
        DesktopWallpaper.AUBERGINE -> if (dark) {
            WallpaperPalette(listOf(0x2C001E, 0x4A1540, 0x77216F, 0xA33A28, 0xE95420), 0xE95420, 0x77216F)
        } else {
            WallpaperPalette(listOf(0xF6F5F4, 0xF8E6DC, 0xF3E4F1, 0xE7E2DE), 0xE95420, 0x77216F)
        }
        DesktopWallpaper.DUSK -> if (dark) {
            WallpaperPalette(listOf(0x1B1033, 0x2E1A4F, 0x4B2A6B, 0x8A3B5C, 0xC8614A), 0xC8614A, 0x4B2A6B)
        } else {
            WallpaperPalette(listOf(0xF5F1FA, 0xEDE3F5, 0xF6E2E4, 0xF3E7DF), 0xC8614A, 0x4B2A6B)
        }
        DesktopWallpaper.OCEAN -> if (dark) {
            WallpaperPalette(listOf(0x041A2B, 0x0B2E45, 0x125069, 0x1B7A86, 0x2FA39A), 0x2FA39A, 0x125069)
        } else {
            WallpaperPalette(listOf(0xF1F7FA, 0xE2F0F5, 0xDDF0EE, 0xE8F2F1), 0x2FA39A, 0x125069)
        }
        DesktopWallpaper.GRAPHITE -> if (dark) {
            WallpaperPalette(listOf(0x101113, 0x1C1D21, 0x2A2C31, 0x3A3D44, 0x4C5058), 0x6B7078, 0x2A2C31)
        } else {
            WallpaperPalette(listOf(0xF6F6F7, 0xECEDEF, 0xE4E5E8, 0xDCDDE0), 0x6B7078, 0x9A9EA6)
        }
    }
}