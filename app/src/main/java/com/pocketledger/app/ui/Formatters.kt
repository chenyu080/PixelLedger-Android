package com.pocketledger.app.ui

import com.pocketledger.app.data.AppCurrency
import com.pocketledger.app.data.BillingPeriod
import com.pocketledger.app.data.ResolvedLanguage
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
    @Volatile
    var currentCurrency: AppCurrency = AppCurrency.CNY
        private set

    @Volatile
    var currentLanguage: ResolvedLanguage = ResolvedLanguage.ZH_CN
        private set

    fun apply(language: ResolvedLanguage, currency: AppCurrency) {
        currentLanguage = language
        currentCurrency = currency
    }

    fun currencySymbol(): String = currentCurrency.symbol

    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.US)
    private val dateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", Locale.US)

    private val dateFmtZh = DateTimeFormatter.ofPattern("yyyy年M月d日", Locale.CHINA)
    private val dateFmtEn = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US)
    private val shortDateFmtZh = DateTimeFormatter.ofPattern("M月d日", Locale.CHINA)
    private val shortDateFmtEn = DateTimeFormatter.ofPattern("MMM d", Locale.US)
    private val monthFmtZh = DateTimeFormatter.ofPattern("yyyy年M月", Locale.CHINA)
    private val monthFmtEn = DateTimeFormatter.ofPattern("MMM yyyy", Locale.US)

    fun formatCents(
        cents: Long,
        showSign: Boolean = false,
        currency: AppCurrency = currentCurrency
    ): String {
        val absCents = abs(cents)
        val major = absCents / 100
        val minor = absCents % 100
        val formatted = if (currency.decimals == 0 && minor == 0L) {
            String.format(Locale.US, "%d", major)
        } else {
            String.format(Locale.US, "%d.%02d", major, minor)
        }
        return when {
            cents < 0 -> "-${currency.symbol}$formatted"
            showSign && cents > 0 -> "+${currency.symbol}$formatted"
            else -> "${currency.symbol}$formatted"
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

    fun formatDate(date: LocalDate, lang: ResolvedLanguage = currentLanguage): String {
        return when (lang) {
            ResolvedLanguage.EN -> date.format(dateFmtEn)
            ResolvedLanguage.ZH_CN, ResolvedLanguage.ZH_TW, ResolvedLanguage.JA -> date.format(dateFmtZh)
        }
    }

    fun formatShortDate(date: LocalDate, lang: ResolvedLanguage = currentLanguage): String {
        return when (lang) {
            ResolvedLanguage.EN -> date.format(shortDateFmtEn)
            ResolvedLanguage.ZH_CN, ResolvedLanguage.ZH_TW, ResolvedLanguage.JA -> date.format(shortDateFmtZh)
        }
    }

    fun formatWeekdayShort(date: LocalDate, lang: ResolvedLanguage = currentLanguage): String {
        return when (lang) {
            ResolvedLanguage.EN -> when (date.dayOfWeek) {
                DayOfWeek.MONDAY -> "Mon"
                DayOfWeek.TUESDAY -> "Tue"
                DayOfWeek.WEDNESDAY -> "Wed"
                DayOfWeek.THURSDAY -> "Thu"
                DayOfWeek.FRIDAY -> "Fri"
                DayOfWeek.SATURDAY -> "Sat"
                DayOfWeek.SUNDAY -> "Sun"
                else -> ""
            }
            ResolvedLanguage.JA -> when (date.dayOfWeek) {
                DayOfWeek.MONDAY -> "月"
                DayOfWeek.TUESDAY -> "火"
                DayOfWeek.WEDNESDAY -> "水"
                DayOfWeek.THURSDAY -> "木"
                DayOfWeek.FRIDAY -> "金"
                DayOfWeek.SATURDAY -> "土"
                DayOfWeek.SUNDAY -> "日"
                else -> ""
            }
            ResolvedLanguage.ZH_TW -> when (date.dayOfWeek) {
                DayOfWeek.MONDAY -> "週一"
                DayOfWeek.TUESDAY -> "週二"
                DayOfWeek.WEDNESDAY -> "週三"
                DayOfWeek.THURSDAY -> "週四"
                DayOfWeek.FRIDAY -> "週五"
                DayOfWeek.SATURDAY -> "週六"
                DayOfWeek.SUNDAY -> "週日"
                else -> ""
            }
            ResolvedLanguage.ZH_CN -> when (date.dayOfWeek) {
                DayOfWeek.MONDAY -> "周一"
                DayOfWeek.TUESDAY -> "周二"
                DayOfWeek.WEDNESDAY -> "周三"
                DayOfWeek.THURSDAY -> "周四"
                DayOfWeek.FRIDAY -> "周五"
                DayOfWeek.SATURDAY -> "周六"
                DayOfWeek.SUNDAY -> "周日"
                else -> ""
            }
        }
    }

    fun formatShortDateWithWeekday(date: LocalDate, lang: ResolvedLanguage = currentLanguage): String {
        return "${formatShortDate(date, lang)} ${formatWeekdayShort(date, lang)}"
    }

    fun formatWeekRange(weekStart: LocalDate, lang: ResolvedLanguage = currentLanguage): String {
        val weekEnd = weekStart.plusDays(6)
        return if (weekStart.year == weekEnd.year) {
            "${formatShortDate(weekStart, lang)} - ${formatShortDate(weekEnd, lang)}"
        } else {
            "${formatDate(weekStart, lang)} - ${formatDate(weekEnd, lang)}"
        }
    }

    fun formatMonth(month: YearMonth, lang: ResolvedLanguage = currentLanguage): String {
        return when (lang) {
            ResolvedLanguage.EN -> month.format(monthFmtEn)
            ResolvedLanguage.ZH_CN, ResolvedLanguage.ZH_TW, ResolvedLanguage.JA -> month.format(monthFmtZh)
        }
    }

    fun formatPeriodTitle(period: BillingPeriod, lang: ResolvedLanguage = currentLanguage): String {
        val base = formatMonth(period.anchorMonth, lang)
        return if (period.isCustomCycle) {
            when (lang) {
                ResolvedLanguage.ZH_CN -> "${base}账期"
                ResolvedLanguage.ZH_TW -> "${base}帳期"
                ResolvedLanguage.EN -> "$base Cycle"
                ResolvedLanguage.JA -> "${base}集計期間"
            }
        } else {
            base
        }
    }

    fun formatPeriodRange(period: BillingPeriod, lang: ResolvedLanguage = currentLanguage): String {
        val start = period.startDate
        val end = period.endDateInclusive
        return if (start.year == end.year) {
            "${formatShortDate(start, lang)} - ${formatShortDate(end, lang)}"
        } else {
            "${formatDate(start, lang)} - ${formatDate(end, lang)}"
        }
    }

    fun formatPeriodWithRange(period: BillingPeriod, lang: ResolvedLanguage = currentLanguage): String {
        val title = formatPeriodTitle(period, lang)
        return if (period.isCustomCycle) {
            when (lang) {
                ResolvedLanguage.EN -> "$title (${formatPeriodRange(period, lang)})"
                else -> "$title（${formatPeriodRange(period, lang)}）"
            }
        } else {
            title
        }
    }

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
