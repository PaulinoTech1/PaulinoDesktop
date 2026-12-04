package com.paulinotech.paulinodesktop

import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale
import kotlin.math.abs

/**
 * Pure offline unit converter for the Command Palette (e.g. "10 km to mi", "72 f to c", "1024 mb to gb").
 * Zero network calls, zero dependencies, instant Enter-to-copy.
 */
internal object QuickConverter {
    private val pattern = Regex(
        """^\s*([+-]?\d+(?:\.\d+)?)\s*([a-zA-Z°]+)\s+(?:to|in)\s+([a-zA-Z°]+)\s*$""",
        RegexOption.IGNORE_CASE
    )

    data class Conversion(val display: String, val copyValue: String, val detail: String)

    fun evaluate(raw: String): Conversion? {
        val match = pattern.matchEntire(raw.trim()) ?: return null
        val amount = match.groupValues[1].toDoubleOrNull() ?: return null
        if (!amount.isFinite()) return null
        val from = normalizeUnit(match.groupValues[2]) ?: return null
        val to = normalizeUnit(match.groupValues[3]) ?: return null
        if (from == to) return null

        val converted = convertTemperature(amount, from, to)
            ?: convertLinear(amount, from, to)
            ?: return null

        val formatted = formatNumber(converted) ?: return null
        val fromLabel = shortLabel(from)
        val toLabel = shortLabel(to)
        val inputFormatted = formatNumber(amount) ?: match.groupValues[1]
        return Conversion(
            display = "$formatted $toLabel",
            copyValue = "$formatted $toLabel",
            detail = "Convert $inputFormatted $fromLabel → $toLabel · Enter to copy"
        )
    }

    private fun convertTemperature(value: Double, from: String, to: String): Double? {
        val temps = setOf("c", "f", "k")
        if (from !in temps || to !in temps) return null
        val celsius = when (from) {
            "c" -> value
            "f" -> (value - 32.0) * 5.0 / 9.0
            "k" -> value - 273.15
            else -> return null
        }
        return when (to) {
            "c" -> celsius
            "f" -> celsius * 9.0 / 5.0 + 32.0
            "k" -> celsius + 273.15
            else -> null
        }
    }

    private fun convertLinear(value: Double, from: String, to: String): Double? {
        val tables = listOf(lengthMeters, massGrams, volumeMilliliters, dataBytes)
        for (table in tables) {
            val fromFactor = table[from]
            val toFactor = table[to]
            if (fromFactor != null && toFactor != null) {
                return (value * fromFactor) / toFactor
            }
        }
        return null
    }

    private val lengthMeters = mapOf(
        "mm" to 0.001,
        "cm" to 0.01,
        "m" to 1.0,
        "km" to 1000.0,
        "in" to 0.0254,
        "ft" to 0.3048,
        "yd" to 0.9144,
        "mi" to 1609.344
    )

    private val massGrams = mapOf(
        "mg" to 0.001,
        "g" to 1.0,
        "kg" to 1000.0,
        "oz" to 28.349523125,
        "lb" to 453.59237
    )

    private val volumeMilliliters = mapOf(
        "ml" to 1.0,
        "l" to 1000.0,
        "floz" to 29.5735295625,
        "cup" to 236.5882365,
        "pt" to 473.176473,
        "qt" to 946.352946,
        "gal" to 3785.411784
    )

    private val dataBytes = mapOf(
        "b" to 1.0,
        "kb" to 1024.0,
        "mb" to 1024.0 * 1024.0,
        "gb" to 1024.0 * 1024.0 * 1024.0,
        "tb" to 1024.0 * 1024.0 * 1024.0 * 1024.0
    )

    private fun normalizeUnit(raw: String): String? = when (raw.lowercase(Locale.US).removePrefix("°")) {
        "c", "celsius" -> "c"
        "f", "fahrenheit" -> "f"
        "k", "kelvin" -> "k"
        "mm", "millimeter", "millimeters" -> "mm"
        "cm", "centimeter", "centimeters" -> "cm"
        "m", "meter", "meters" -> "m"
        "km", "kilometer", "kilometers" -> "km"
        "in", "inch", "inches" -> "in"
        "ft", "foot", "feet" -> "ft"
        "yd", "yard", "yards" -> "yd"
        "mi", "mile", "miles" -> "mi"
        "mg", "milligram", "milligrams" -> "mg"
        "g", "gram", "grams" -> "g"
        "kg", "kilogram", "kilograms" -> "kg"
        "oz", "ounce", "ounces" -> "oz"
        "lb", "lbs", "pound", "pounds" -> "lb"
        "ml", "milliliter", "milliliters" -> "ml"
        "l", "liter", "liters" -> "l"
        "floz" -> "floz"
        "cup", "cups" -> "cup"
        "pt", "pint", "pints" -> "pt"
        "qt", "quart", "quarts" -> "qt"
        "gal", "gallon", "gallons" -> "gal"
        "b", "byte", "bytes" -> "b"
        "kb" -> "kb"
        "mb" -> "mb"
        "gb" -> "gb"
        "tb" -> "tb"
        else -> null
    }

    private fun shortLabel(unit: String): String = when (unit) {
        "c" -> "°C"
        "f" -> "°F"
        "k" -> "K"
        "l" -> "L"
        "kb" -> "KB"
        "mb" -> "MB"
        "gb" -> "GB"
        "tb" -> "TB"
        "b" -> "B"
        else -> unit
    }

    private fun formatNumber(value: Double): String? {
        if (!value.isFinite()) return null
        val cleaned = if (abs(value) < 1e-12) 0.0 else value
        if (abs(cleaned) >= 1e15) return null
        return try {
            BigDecimal.valueOf(cleaned)
                .setScale(4, RoundingMode.HALF_UP)
                .stripTrailingZeros()
                .toPlainString()
        } catch (_: NumberFormatException) {
            null
        }
    }
}
