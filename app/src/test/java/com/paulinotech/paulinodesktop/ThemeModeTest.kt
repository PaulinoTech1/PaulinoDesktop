package com.paulinotech.paulinodesktop

import org.junit.Assert.assertEquals
import org.junit.Test

class ThemeModeTest {
    @Test fun unknownStoredThemeFallsBackToDark() {
        assertEquals(ThemeMode.DARK, ThemeMode.parse("FUTURE_VALUE"))
    }

    @Test fun wallpaperDefaultsToTheOriginalAubergine() {
        assertEquals(DesktopWallpaper.AUBERGINE, DesktopWallpaper.parse(null))
        assertEquals(DesktopWallpaper.AUBERGINE, DesktopWallpaper.parse("FUTURE_VALUE"))
        assertEquals(DesktopWallpaper.OCEAN, DesktopWallpaper.parse("OCEAN"))
    }

    @Test fun defaultWallpaperKeepsTheOriginalColors() {
        val dark = WallpaperPalettes.of(DesktopWallpaper.AUBERGINE, dark = true)
        assertEquals(listOf(0x2C001E, 0x4A1540, 0x77216F, 0xA33A28, 0xE95420), dark.gradient)
        assertEquals(0xE95420, dark.glowTop)
        assertEquals(0x77216F, dark.glowBottom)
        val light = WallpaperPalettes.of(DesktopWallpaper.AUBERGINE, dark = false)
        assertEquals(listOf(0xF6F5F4, 0xF8E6DC, 0xF3E4F1, 0xE7E2DE), light.gradient)
    }

    @Test fun everyWallpaperHasADarkAndLightGradient() {
        DesktopWallpaper.entries.forEach { choice ->
            org.junit.Assert.assertTrue(WallpaperPalettes.of(choice, dark = true).gradient.size >= 2)
            org.junit.Assert.assertTrue(WallpaperPalettes.of(choice, dark = false).gradient.size >= 2)
        }
    }

    @Test fun notificationAccessIsOfferedOnceAndNeverWhenAlreadyAllowed() {
        org.junit.Assert.assertTrue(Onboarding.shouldOfferAccess(offered = false, granted = false))
        org.junit.Assert.assertFalse(Onboarding.shouldOfferAccess(offered = true, granted = false))
        org.junit.Assert.assertFalse(Onboarding.shouldOfferAccess(offered = false, granted = true))
    }
}
