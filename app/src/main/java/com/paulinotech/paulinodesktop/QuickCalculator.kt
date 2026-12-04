package com.paulinotech.paulinodesktop

import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.abs
import kotlin.math.pow

/**
 * Pure offline calculator for the Command Palette (e.g. "1450 * 0.15", "(120 + 45) / 3", "15% of 80").
 * Requires at least one math operator so plain numbers and app names never trigger it.
 */
internal object QuickCalculator {
    private val percentOfPattern = Regex("""^\s*([+-]?\d+(?:\.\d+)?)\s*%\s+of\s+([+-]?\d+(?:\.\d+)?)\s*$""", RegexOption.IGNORE_CASE)
    private val allowedChars = Regex("""^[\d\s+\-*/^().%×÷xX,]+$""")

    fun evaluate(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.length < 2 || trimmed.length > 120) return null

        percentOfPattern.matchEntire(trimmed)?.let { match ->
            val pct = match.groupValues[1].toDoubleOrNull() ?: return null
            val base = match.groupValues[2].toDoubleOrNull() ?: return null
            return format((pct / 100.0) * base)
        }

        if (!allowedChars.matches(trimmed)) return null

        val normalized = trimmed
            .replace(",", "")
            .replace("×", "*")
            .replace("÷", "/")
            .replace(Regex("""(?<=[\d)\s])[xX](?=[\d(\s])"""), "*")

        if (!normalized.any { it in "+-*/^%" }) return null
        if (normalized.none { it.isDigit() }) return null
        // A bare negative number like "-5" is not a calculation.
        if (Regex("""^\s*[+-]?\d+(?:\.\d+)?\s*$""").matches(normalized)) return null

        val parser = Parser(normalized)
        val value = parser.parse() ?: return null
        if (!value.isFinite()) return null
        return format(value)
    }

    internal fun format(value: Double): String? {
        if (!value.isFinite()) return null
        val cleaned = if (abs(value) < 1e-12) 0.0 else value
        if (abs(cleaned) >= 1e15) return null
        return try {
            val bd = BigDecimal.valueOf(cleaned)
                .setScale(8, RoundingMode.HALF_UP)
                .stripTrailingZeros()
            bd.toPlainString()
        } catch (_: NumberFormatException) {
            null
        }
    }

    private class Parser(private val input: String) {
        private var pos = 0

        fun parse(): Double? {
            val result = parseExpression() ?: return null
            skipWhitespace()
            return if (pos == input.length) result else null
        }

        private fun skipWhitespace() {
            while (pos < input.length && input[pos].isWhitespace()) pos++
        }

        private fun parseExpression(): Double? {
            var left = parseTerm() ?: return null
            while (true) {
                skipWhitespace()
                val op = peek() ?: break
                if (op != '+' && op != '-') break
                pos++
                val right = parseTerm() ?: return null
                left = if (op == '+') left + right else left - right
            }
            return left
        }

        private fun parseTerm(): Double? {
            var left = parsePower() ?: return null
            while (true) {
                skipWhitespace()
                val op = peek() ?: break
                if (op != '*' && op != '/') break
                pos++
                val right = parsePower() ?: return null
                left = if (op == '*') left * right else {
                    if (right == 0.0) return null
                    left / right
                }
            }
            return left
        }

        private fun parsePower(): Double? {
            val base = parseUnary() ?: return null
            skipWhitespace()
            if (peek() == '^') {
                pos++
                val exp = parsePower() ?: return null
                if (abs(exp) > 1000.0) return null
                return base.pow(exp)
            }
            return base
        }

        private fun parseUnary(): Double? {
            skipWhitespace()
            return when (peek()) {
                '+' -> { pos++; parseUnary() }
                '-' -> { pos++; parseUnary()?.let { -it } }
                else -> parsePostfix()
            }
        }

        private fun parsePostfix(): Double? {
            var value = parsePrimary() ?: return null
            while (true) {
                skipWhitespace()
                if (peek() == '%') {
                    pos++
                    value /= 100.0
                } else {
                    break
                }
            }
            return value
        }

        private fun parsePrimary(): Double? {
            skipWhitespace()
            if (peek() == '(') {
                pos++
                val inner = parseExpression() ?: return null
                skipWhitespace()
                if (peek() != ')') return null
                pos++
                return inner
            }
            return parseNumber()
        }

        private fun parseNumber(): Double? {
            skipWhitespace()
            val start = pos
            var sawDot = false
            var sawDigit = false
            while (pos < input.length) {
                val ch = input[pos]
                when {
                    ch.isDigit() -> { sawDigit = true; pos++ }
                    ch == '.' && !sawDot -> { sawDot = true; pos++ }
                    else -> break
                }
            }
            if (!sawDigit) return null
            return input.substring(start, pos).toDoubleOrNull()
        }

        private fun peek(): Char? = if (pos < input.length) input[pos] else null
    }
}
