package com.paulinotech.paulinodesktop

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class QuickCalculatorTest {
    @Test fun evaluatesArithmeticAndPrecedence() {
        assertEquals("14", QuickCalculator.evaluate("2 + 3 * 4"))
        assertEquals("20", QuickCalculator.evaluate("(2 + 3) * 4"))
        assertEquals("55", QuickCalculator.evaluate("(120 + 45) / 3"))
        assertEquals("1024", QuickCalculator.evaluate("2^10"))
        assertEquals("217.5", QuickCalculator.evaluate("1450 * 0.15"))
    }

    @Test fun evaluatesPercentagesAndFriendlyOperators() {
        assertEquals("12", QuickCalculator.evaluate("15% of 80"))
        assertEquals("24", QuickCalculator.evaluate("6 x 4"))
        assertEquals("24", QuickCalculator.evaluate("6 × 4"))
        assertEquals("5", QuickCalculator.evaluate("20 ÷ 4"))
        assertEquals("25", QuickCalculator.evaluate("50% * 50"))
    }

    @Test fun rejectsNonMathAndInvalidExpressions() {
        assertNull(QuickCalculator.evaluate("settings"))
        assertNull(QuickCalculator.evaluate("42"))
        assertNull(QuickCalculator.evaluate("-5"))
        assertNull(QuickCalculator.evaluate("10 / 0"))
        assertNull(QuickCalculator.evaluate("2 + (3"))
        assertNull(QuickCalculator.evaluate(""))
    }
}
