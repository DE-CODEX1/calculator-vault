package com.example.ui.calculator

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.cosh
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sinh
import kotlin.math.sqrt
import kotlin.math.tan
import kotlin.math.tanh

/**
 * Pure-Kotlin scientific expression evaluator & formatter.
 * Supports: +, −, ×, ÷, %, ^, ! (factorial 0..20), √(...),
 * sin/cos/tan/asin/acos/atan (DEG/RAD), sinh/cosh/tanh,
 * lg/log (base 10), ln, e, π, parentheses, unary minus,
 * implicit closing parens, and raw Double evaluation for memory keys.
 */
object CalculatorEngine {

    private val commaSymbols = DecimalFormatSymbols(Locale.US)
    private val integerFormat = DecimalFormat("#,##,###", commaSymbols)
    private val resultFormat = DecimalFormat("#,##,###.########", commaSymbols)
    private val plainMemoryFormat = DecimalFormat("#.########", commaSymbols)
    private val randFormat = DecimalFormat("0.######", commaSymbols)

    fun evaluate(expression: String, isDegree: Boolean = true): String? {
        val raw = evaluateRaw(expression, isDegree) ?: return null
        return resultFormat.format(raw)
    }

    fun evaluateRaw(expression: String, isDegree: Boolean = true): Double? {
        if (expression.isBlank()) return null

        var formatted = expression
            .replace("×", "*")
            .replace("÷", "/")
            .replace("−", "-")
            .replace(",", "")
            .replace("√", "sqrt")
            .trim()

        // Strip dangling binary operator for smooth live preview
        formatted = formatted.trimEnd { it in charArrayOf('+', '-', '*', '/', '^') }
        if (formatted.isEmpty()) return null

        // Auto-close unmatched parentheses
        val openCount = formatted.count { it == '(' }
        val closeCount = formatted.count { it == ')' }
        if (openCount > closeCount) {
            formatted += ")".repeat(openCount - closeCount)
        }

        return try {
            val result = ScientificParser(formatted, isDegree).parse()
            if (result.isNaN() || result.isInfinite()) null else result
        } catch (_: Exception) {
            null
        }
    }

    fun formatMemory(value: Double): String = plainMemoryFormat.format(value)

    fun formatRandom(value: Double): String = randFormat.format(value)

    fun formatWithCommas(expression: String): String {
        if (expression.isEmpty()) return ""
        return expression.replace(Regex("\\d+(\\.\\d+)?")) { match ->
            val raw = match.value
            if (raw.contains('.')) {
                val parts = raw.split('.')
                val left = parts[0].toLongOrNull()?.let { integerFormat.format(it) } ?: parts[0]
                "$left.${parts.getOrElse(1) { "" }}"
            } else {
                raw.toLongOrNull()?.let { integerFormat.format(it) } ?: raw
            }
        }
    }

    fun extractPinCandidate(expression: String): String? {
        val trimmed = expression.trim()
        return if (trimmed.length in 4..6 && trimmed.all { it in '0'..'9' }) trimmed else null
    }

    private class ScientificParser(
        private val input: String,
        private val isDegree: Boolean
    ) {
        private var pos = 0

        fun parse(): Double {
            val value = parseAddSub()
            skipSpaces()
            if (pos < input.length) throw IllegalArgumentException("Unexpected token at $pos")
            return value
        }

        private fun skipSpaces() {
            while (pos < input.length && input[pos].isWhitespace()) pos++
        }

        private fun parseAddSub(): Double {
            var left = parseMulDiv()
            while (true) {
                skipSpaces()
                if (pos >= input.length) break
                when (input[pos]) {
                    '+' -> {
                        pos++
                        left += parseMulDiv()
                    }
                    '-' -> {
                        pos++
                        left -= parseMulDiv()
                    }
                    else -> break
                }
            }
            return left
        }

        private fun parseMulDiv(): Double {
            var left = parseUnary()
            while (true) {
                skipSpaces()
                if (pos >= input.length) break
                val next = input[pos]
                when {
                    next == '*' -> {
                        pos++
                        left *= parseUnary()
                    }
                    next == '/' -> {
                        pos++
                        val right = parseUnary()
                        if (right == 0.0) throw ArithmeticException("Division by zero")
                        left /= right
                    }
                    // Implicit multiplication: 2(3), 2π, 2e^(1), 2sin(30), 2sqrt(9)
                    next == '(' || next == 'π' || next.isLetter() -> left *= parseUnary()
                    else -> break
                }
            }
            return left
        }

        private fun parseUnary(): Double {
            skipSpaces()
            if (pos < input.length && input[pos] == '+') {
                pos++
                return parseUnary()
            }
            if (pos < input.length && input[pos] == '-') {
                pos++
                return -parseUnary()
            }
            return parsePower()
        }

        private fun parsePower(): Double {
            val base = parsePostfix()
            skipSpaces()
            return if (pos < input.length && input[pos] == '^') {
                pos++
                base.pow(parseUnary())
            } else {
                base
            }
        }

        private fun parsePostfix(): Double {
            var value = parsePrimary()
            while (true) {
                skipSpaces()
                if (pos >= input.length) break
                when (input[pos]) {
                    '!' -> {
                        pos++
                        val n = value.toInt()
                        if (n < 0 || n > 20 || value != n.toDouble()) {
                            throw IllegalArgumentException("Invalid factorial operand")
                        }
                        var fact = 1.0
                        for (i in 2..n) fact *= i
                        value = fact
                    }
                    '%' -> {
                        pos++
                        value /= 100.0
                    }
                    else -> break
                }
            }
            return value
        }

        private fun parsePrimary(): Double {
            skipSpaces()
            if (pos >= input.length) throw IllegalArgumentException("Unexpected end")

            val ch = input[pos]
            if (ch == 'π') {
                pos++
                return Math.PI
            }
            if (ch == '(') {
                pos++
                val value = parseAddSub()
                skipSpaces()
                if (pos < input.length && input[pos] == ')') pos++
                return value
            }

            if (ch.isDigit() || ch == '.') {
                val start = pos
                var hasDot = false
                while (pos < input.length && (input[pos].isDigit() || (input[pos] == '.' && !hasDot))) {
                    if (input[pos] == '.') hasDot = true
                    pos++
                }
                return input.substring(start, pos).toDouble()
            }

            if (ch.isLetter()) {
                val start = pos
                while (pos < input.length && input[pos].isLetter()) pos++
                val name = input.substring(start, pos).lowercase(Locale.US)
                if (name == "e") return Math.E
                skipSpaces()
                val arg = parsePrimary()
                return when (name) {
                    "sin" -> if (isDegree) sin(Math.toRadians(arg)) else sin(arg)
                    "cos" -> if (isDegree) cos(Math.toRadians(arg)) else cos(arg)
                    "tan" -> if (isDegree) tan(Math.toRadians(arg)) else tan(arg)
                    "asin" -> {
                        if (arg < -1.0 || arg > 1.0) throw IllegalArgumentException("asin domain error")
                        val r = asin(arg)
                        if (isDegree) Math.toDegrees(r) else r
                    }
                    "acos" -> {
                        if (arg < -1.0 || arg > 1.0) throw IllegalArgumentException("acos domain error")
                        val r = acos(arg)
                        if (isDegree) Math.toDegrees(r) else r
                    }
                    "atan" -> {
                        val r = atan(arg)
                        if (isDegree) Math.toDegrees(r) else r
                    }
                    "sinh" -> sinh(arg)
                    "cosh" -> cosh(arg)
                    "tanh" -> tanh(arg)
                    "log", "lg" -> {
                        if (arg <= 0.0) throw IllegalArgumentException("log domain error")
                        log10(arg)
                    }
                    "ln" -> {
                        if (arg <= 0.0) throw IllegalArgumentException("ln domain error")
                        ln(arg)
                    }
                    "sqrt" -> {
                        if (arg < 0.0) throw IllegalArgumentException("sqrt domain error")
                        sqrt(arg)
                    }
                    else -> throw IllegalArgumentException("Unknown function: $name")
                }
            }

            throw IllegalArgumentException("Unexpected character: $ch")
        }
    }
}
