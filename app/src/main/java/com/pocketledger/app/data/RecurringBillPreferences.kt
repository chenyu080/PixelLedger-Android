package com.pocketledger.app.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID

enum class RecurringFrequency(val key: String, val label: String) {
    MONTHLY("MONTHLY", "每月"),
    WEEKLY("WEEKLY", "每周");

    companion object {
        fun fromKey(key: String?): RecurringFrequency {
            return entries.firstOrNull { it.key == key } ?: MONTHLY
        }
    }
}

data class RecurringBill(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val type: String,
    val amountInCents: Long,
    val category: String,
    val note: String = "",
    val frequency: RecurringFrequency = RecurringFrequency.MONTHLY,
    val dayOfPeriod: Int = 1, // MONTHLY: 1..31; WEEKLY: 1(周一)..7(周日)
    val autoPost: Boolean = false,
    val enabled: Boolean = true,
    val nextDueDateEpochDay: Long = LocalDate.now().toEpochDay()
) {
    val isExpense: Boolean
        get() = type == TransactionEntity.TYPE_EXPENSE

    val nextDueDate: LocalDate
        get() = LocalDate.ofEpochDay(nextDueDateEpochDay)

    fun scheduleLabel(): String {
        return when (frequency) {
            RecurringFrequency.MONTHLY -> "每月 ${dayOfPeriod.coerceIn(1, 31)} 日"
            RecurringFrequency.WEEKLY -> {
                val dayName = when (dayOfPeriod.coerceIn(1, 7)) {
                    1 -> "一"
                    2 -> "二"
                    3 -> "三"
                    4 -> "四"
                    5 -> "五"
                    6 -> "六"
                    else -> "日"
                }
                "每周$dayName"
            }
        }
    }
}

data class DueRecurringOccurrence(
    val bill: RecurringBill,
    val dueDate: LocalDate
)

object RecurringSchedule {

    fun firstDueDate(
        frequency: RecurringFrequency,
        dayOfPeriod: Int,
        today: LocalDate = LocalDate.now(),
        includeToday: Boolean = true
    ): LocalDate {
        return when (frequency) {
            RecurringFrequency.MONTHLY -> {
                val targetDay = dayOfPeriod.coerceIn(1, 31)
                val thisMonth = YearMonth.from(today)
                val candidate = thisMonth.atDay(targetDay.coerceAtMost(thisMonth.lengthOfMonth()))
                val valid = if (includeToday) !candidate.isBefore(today) else candidate.isAfter(today)
                if (valid) {
                    candidate
                } else {
                    val nextMonth = thisMonth.plusMonths(1)
                    nextMonth.atDay(targetDay.coerceAtMost(nextMonth.lengthOfMonth()))
                }
            }

            RecurringFrequency.WEEKLY -> {
                val targetDow = DayOfWeek.of(dayOfPeriod.coerceIn(1, 7))
                var d = if (includeToday) today else today.plusDays(1)
                while (d.dayOfWeek != targetDow) {
                    d = d.plusDays(1)
                }
                d
            }
        }
    }

    fun nextAfter(
        currentDue: LocalDate,
        frequency: RecurringFrequency,
        dayOfPeriod: Int
    ): LocalDate {
        return when (frequency) {
            RecurringFrequency.MONTHLY -> {
                val targetDay = dayOfPeriod.coerceIn(1, 31)
                val nextMonth = YearMonth.from(currentDue).plusMonths(1)
                nextMonth.atDay(targetDay.coerceAtMost(nextMonth.lengthOfMonth()))
            }

            RecurringFrequency.WEEKLY -> currentDue.plusWeeks(1)
        }
    }
}

class RecurringBillPreferences(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    fun getAll(): List<RecurringBill> {
        val raw = prefs.getString(KEY_RECURRING_JSON, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            val result = mutableListOf<RecurringBill>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id").ifBlank { UUID.randomUUID().toString() }
                val title = obj.optString("title").trim()
                val type = obj.optString("type").trim()
                val amount = obj.optLong("amountInCents", 0L)
                val category = obj.optString("category").trim()
                val note = obj.optString("note", "").trim()
                val freq = RecurringFrequency.fromKey(obj.optString("frequency"))
                val day = obj.optInt("dayOfPeriod", 1)
                val autoPost = obj.optBoolean("autoPost", false)
                val enabled = obj.optBoolean("enabled", true)
                val nextEpoch = obj.optLong("nextDueDateEpochDay", LocalDate.now().toEpochDay())

                if ((type == TransactionEntity.TYPE_EXPENSE || type == TransactionEntity.TYPE_INCOME) &&
                    amount > 0L &&
                    category.isNotEmpty()
                ) {
                    result.add(
                        RecurringBill(
                            id = id,
                            title = title.ifEmpty { category },
                            type = type,
                            amountInCents = amount,
                            category = category,
                            note = note,
                            frequency = freq,
                            dayOfPeriod = day,
                            autoPost = autoPost,
                            enabled = enabled,
                            nextDueDateEpochDay = nextEpoch
                        )
                    )
                }
            }
            result
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveAll(list: List<RecurringBill>) {
        val arr = JSONArray()
        list.forEach { bill ->
            arr.put(
                JSONObject().apply {
                    put("id", bill.id)
                    put("title", bill.title)
                    put("type", bill.type)
                    put("amountInCents", bill.amountInCents)
                    put("category", bill.category)
                    put("note", bill.note)
                    put("frequency", bill.frequency.key)
                    put("dayOfPeriod", bill.dayOfPeriod)
                    put("autoPost", bill.autoPost)
                    put("enabled", bill.enabled)
                    put("nextDueDateEpochDay", bill.nextDueDateEpochDay)
                }
            )
        }
        prefs.edit().putString(KEY_RECURRING_JSON, arr.toString()).apply()
    }

    fun upsert(bill: RecurringBill) {
        val current = getAll().toMutableList()
        val idx = current.indexOfFirst { it.id == bill.id }
        if (idx >= 0) {
            current[idx] = bill
        } else {
            current.add(bill)
        }
        saveAll(current)
    }

    fun delete(id: String) {
        val current = getAll().filterNot { it.id == id }
        saveAll(current)
    }

    companion object {
        private const val PREFS_NAME = "pocket_ledger_recurring_prefs"
        private const val KEY_RECURRING_JSON = "recurring_bills_json"
    }
}
