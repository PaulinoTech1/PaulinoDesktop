package com.paulinotech.paulinodesktop

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class QuickConverterTest {
    @Test fun convertsTemperatureLengthMassVolumeAndData() {
        assertEquals("22.2222 °C", QuickConverter.evaluate("72 f to c")?.display)
        assertEquals("32 °F", QuickConverter.evaluate("0 c in f")?.display)
        assertEquals("6.2137 mi", QuickConverter.evaluate("10 km to mi")?.display)
        assertEquals("152.4 cm", QuickConverter.evaluate("5 ft to cm")?.display)
        assertEquals("2.2046 lb", QuickConverter.evaluate("1 kg to lb")?.display)
        assertEquals("3.7854 L", QuickConverter.evaluate("1 gal to l")?.display)
        assertEquals("1 GB", QuickConverter.evaluate("1024 mb to gb")?.display)
    }

    @Test fun rejectsIncompatibleSameUnitOrNonQueries() {
        assertNull(QuickConverter.evaluate("10 km to km"))
        assertNull(QuickConverter.evaluate("10 km to kg"))
        assertNull(QuickConverter.evaluate("open settings"))
        assertNull(QuickConverter.evaluate("10 foo to bar"))
    }
}
