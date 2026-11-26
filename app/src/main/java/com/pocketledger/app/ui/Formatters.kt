package com.pocketledger.app.ui

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

object Formatters {
    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.CHINA)
    private val dateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", Locale.CHINA)
    private val dateFormatter = DateTimeFormatter.ofPattern("yyyy年M月d日", Locale.CHINA)
    private val shortDateFormatter = DateTimeFormatter.ofPattern("M月d日", Locale.CHINA)
    private val monthFormatter = DateTimeFormatter.ofPattern("yyyy年M月", Locale.CHINA)

    fun formatCents(cents: Long, showSign: Boolean = false): String {
        val absCents = abs(cents)
        val yuan = absCents / 100
        val fen = absCents % 100
        val formatted = String.format(Locale.US, "%d.%02d", yuan, fen)
        return when {
            cents < 0 -> "-¥$formatted"
            showSign && cents > 0 -> "+¥$formatted"
            else -> "¥$formatted"
        }
    }

    fun formatTime(timestamp: Long): String {
        val dt = LocalDateTime.ofInstant(Instant.ofEpochMilli(timestamp), ZoneId.systemDefault())
        return dt.format(timeFormatter)
    }

    fun formatDateTime(timestamp: Long): String {
        val dt = LocalDateTime.ofInstant(Instant.ofEpochMilli(timestamp), ZoneId.systemDefault())
        return dt.format(dateTimeFormatter)
    }

    fun formatDate(date: LocalDate): String = date.format(dateFormatter)

    fun formatShortDateWithWeekday(date: LocalDate): String {
        val weekday = when (date.dayOfWeek) {
            DayOfWeek.MONDAY -> "周一"
            DayOfWeek.TUESDAY -> "周二"
            DayOfWeek.WEDNESDAY -> "周三"
            DayOfWeek.THURSDAY -> "周四"
            DayOfWeek.FRIDAY -> "周五"
            DayOfWeek.SATURDAY -> "周六"
            DayOfWeek.SUNDAY -> "周日"
            else -> ""
        }
        return "${date.format(shortDateFormatter)} $weekday"
    }

    fun formatMonth(month: YearMonth): String = month.format(monthFormatter)

    fun parseYuanToCents(input: String): Long? {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return null
        val regex = Regex("""^\d+(\.\d{0,2})?$""")
        if (!regex.matches(trimmed)) return null
        val parts = trimmed.split(".")
        val yuan = parts[0].toLongOrNull() ?: return null
        val fen = if (parts.size == 2) {
            parts[1].padEnd(2, '0').toLongOrNull() ?: return null
        } else {
            0L
        }
        val total = yuan * 100 + fen
        return if (total > 0L) total else null
    }
}
