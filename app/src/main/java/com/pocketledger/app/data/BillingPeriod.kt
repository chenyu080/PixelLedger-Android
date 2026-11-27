package com.pocketledger.app.data

import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.ChronoUnit

data class BillingCycleConfig(
    val isCustomCycle: Boolean = false,
    val customStartDay: Int = 15
) {
    val effectiveStartDay: Int
        get() = if (isCustomCycle) customStartDay.coerceIn(1, 31) else 1
}

data class BillingPeriod(
    val anchorMonth: YearMonth,
    val startDay: Int = 1
) {
    val normalizedStartDay: Int
        get() = startDay.coerceIn(1, 31)

    val isCustomCycle: Boolean
        get() = normalizedStartDay > 1

    val startDate: LocalDate
        get() = startDateFor(anchorMonth, normalizedStartDay)

    val endDateExclusive: LocalDate
        get() = startDateFor(anchorMonth.plusMonths(1), normalizedStartDay)

    val endDateInclusive: LocalDate
        get() = endDateExclusive.minusDays(1)

    val totalDays: Int
        get() = ChronoUnit.DAYS.between(startDate, endDateExclusive).toInt().coerceAtLeast(1)

    fun rangeMillis(zone: ZoneId = ZoneId.systemDefault()): Pair<Long, Long> {
        val start = startDate.atStartOfDay(zone).toInstant().toEpochMilli()
        val end = endDateExclusive.atStartOfDay(zone).toInstant().toEpochMilli()
        return start to end
    }

    fun contains(date: LocalDate): Boolean {
        return !date.isBefore(startDate) && date.isBefore(endDateExclusive)
    }

    fun isCurrent(referenceDate: LocalDate = LocalDate.now()): Boolean {
        return contains(referenceDate)
    }

    fun isPast(referenceDate: LocalDate = LocalDate.now()): Boolean {
        return !referenceDate.isBefore(endDateExclusive)
    }

    fun isFuture(referenceDate: LocalDate = LocalDate.now()): Boolean {
        return referenceDate.isBefore(startDate)
    }

    /** 本账期内已过天数（含参考日）；历史账期为整期天数；未来账期为 0 */
    fun elapsedDays(referenceDate: LocalDate = LocalDate.now()): Int {
        return when {
            isPast(referenceDate) -> totalDays
            isFuture(referenceDate) -> 0
            else -> (ChronoUnit.DAYS.between(startDate, referenceDate).toInt() + 1)
                .coerceIn(1, totalDays)
        }
    }

    /** 本账期内剩余可用天数（含参考日）；历史账期为 0；未来账期为整期天数 */
    fun remainingDays(referenceDate: LocalDate = LocalDate.now()): Int {
        return when {
            isPast(referenceDate) -> 0
            isFuture(referenceDate) -> totalDays
            else -> ChronoUnit.DAYS.between(referenceDate, endDateExclusive).toInt()
                .coerceAtLeast(1)
        }
    }

    fun plusPeriods(months: Long): BillingPeriod {
        return BillingPeriod(anchorMonth.plusMonths(months), normalizedStartDay)
    }

    companion object {
        fun startDateFor(month: YearMonth, startDay: Int): LocalDate {
            val clampedDay = startDay.coerceIn(1, month.lengthOfMonth())
            return month.atDay(clampedDay)
        }

        fun containing(date: LocalDate, startDay: Int): BillingPeriod {
            val normalized = startDay.coerceIn(1, 31)
            val ym = YearMonth.from(date)
            val thisMonthStart = startDateFor(ym, normalized)
            val anchor = if (!date.isBefore(thisMonthStart)) ym else ym.minusMonths(1)
            return BillingPeriod(anchor, normalized)
        }
    }
}
