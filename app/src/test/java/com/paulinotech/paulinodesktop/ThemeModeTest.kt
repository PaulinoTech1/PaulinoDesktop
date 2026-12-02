package com.paulinotech.paulinodesktop

import org.junit.Assert.assertEquals
import org.junit.Test

class ThemeModeTest {
    @Test fun unknownStoredThemeFallsBackToDark() {
        assertEquals(ThemeMode.DARK, ThemeMode.parse("FUTURE_VALUE"))
    }
}
