package com.pocketledger.app.ui

import kotlin.math.roundToLong

object AmountExpressionEvaluator {

    private val allowedChars = setOf('0', '1', '2', '3', '4', '5', '6', '7', '8', '9', '.', '+', '-', '*', '/', '×', '÷', ' ')
    private val operatorChars = setOf('+', '-', '*', '/', '×', '÷')

    fun sanitizeInput(raw: String): String {
        return raw
            .replace('＋', '+')
            .replace('－', '-')
            .replace('x', '×')
            .replace('X', '×')
            .filter { it in allowedChars }
            .take(40)
    }

    fun containsOperator(input: String): Boolean {
        val s = input.trim()
        if (s.length <= 1) return false
        return s.drop(1).any { it in operatorChars }
    }

    fun appendOperator(current: String, op: Char): String {
        val trimmed = current.trimEnd()
        if (trimmed.isEmpty()) return ""
        val last = trimmed.last()
        return if (last in operatorChars || last == '.') {
            trimmed.dropLast(1) + op
        } else {
            trimmed + op
        }
    }

    /** 计算四则运算算式并返回正整数分；若格式非法或结果 <= 0 返回 null */
    fun evaluateToCents(input: String): Long? {
        val value = evaluateToDouble(input) ?: return null
        if (value.isNaN() || value.isInfinite() || value <= 0.0) return null
        val cents = (value * 100.0).roundToLong()
        return if (cents > 0L) cents else null
    }

    fun evaluateToDouble(input: String): Double? {
        val normalized = input
            .replace(" ", "")
            .replace('×', '*')
            .replace('÷', '/')
        if (normalized.isEmpty()) return null
        if (normalized.last() in setOf('+', '-', '*', '/')) return null

        val parser = Parser(normalized)
        val result = parser.parseExpression() ?: return null
        if (!parser.isAtEnd()) return null
        return if (result.isNaN() || result.isInfinite()) null else result
    }

    private class Parser(private val text: String) {
        private var pos = 0

        fun isAtEnd(): Boolean = pos >= text.length

        fun parseExpression(): Double? {
            var left = parseTerm() ?: return null
            while (pos < text.length) {
                val ch = text[pos]
                if (ch == '+' || ch == '-') {
                    pos++
                    val right = parseTerm() ?: return null
                    left = if (ch == '+') left + right else left - right
                } else {
                    break
                }
            }
            return left
        }

        private fun parseTerm(): Double? {
            var left = parseFactor() ?: return null
            while (pos < text.length) {
                val ch = text[pos]
                if (ch == '*' || ch == '/') {
                    pos++
                    val right = parseFactor() ?: return null
                    if (ch == '/' && right == 0.0) return null
                    left = if (ch == '*') left * right else left / right
                } else {
                    break
                }
            }
            return left
        }

        private fun parseFactor(): Double? {
            if (pos >= text.length) return null
            if (text[pos] == '+') {
                pos++
                return parseFactor()
            }
            if (text[pos] == '-') {
                pos++
                val v = parseFactor() ?: return null
                return -v
            }
            val start = pos
            var dotCount = 0
            while (pos < text.length) {
                val ch = text[pos]
                if (ch.isDigit()) {
                    pos++
                } else if (ch == '.') {
                    dotCount++
                    if (dotCount > 1) return null
                    pos++
                } else {
                    break
                }
            }
            if (start == pos) return null
            val numStr = text.substring(start, pos)
            if (numStr == ".") return null
            return numStr.toDoubleOrNull()
        }
    }
}
