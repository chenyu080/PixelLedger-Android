package com.pocketledger.app.data

import android.content.Context
import org.json.JSONObject
import java.time.LocalDate
import java.time.YearMonth

enum class BudgetAlertLevel {
    NONE,      // 未设置预算
    SAFE,      // 预算充足
    WARNING,   // 达到预警阈值
    EXCEEDED   // 超出预算
}

data class BudgetConfig(
    val budgetInCents: Long,
    val warningThresholdPercent: Int,
    val isCustomForMonth: Boolean
)

data class CategoryBudgetStatus(
    val category: String,
    val budgetInCents: Long,
    val spentInCents: Long,
    val warningThresholdPercent: Int
) {
    val remainingInCents: Long
        get() = budgetInCents - spentInCents

    val usageRatio: Float
        get() = if (budgetInCents > 0L) {
            spentInCents.toFloat() / budgetInCents.toFloat()
        } else {
            0f
        }

    val usagePercent: Float
        get() = usageRatio * 100f

    val alertLevel: BudgetAlertLevel
        get() = when {
            budgetInCents <= 0L -> BudgetAlertLevel.NONE
            spentInCents >= budgetInCents -> BudgetAlertLevel.EXCEEDED
            usagePercent >= warningThresholdPercent -> BudgetAlertLevel.WARNING
            else -> BudgetAlertLevel.SAFE
        }
}

data class BudgetAlertPayload(
    val monthSummary: BudgetSummary?,
    val categoryAlert: CategoryBudgetStatus?
)

data class BudgetBackupSnapshot(
    val defaultBudgetInCents: Long,
    val warningThresholdPercent: Int,
    val monthOverrides: Map<String, Long>,
    val categoryBudgets: Map<String, Long>
)

data class BudgetSummary(
    val yearMonth: YearMonth,
    val budgetInCents: Long,
    val spentInCents: Long,
    val warningThresholdPercent: Int,
    val isCustomForMonth: Boolean,
    val referenceDate: LocalDate = LocalDate.now()
) {
    val hasBudget: Boolean
        get() = budgetInCents > 0L

    val remainingInCents: Long
        get() = budgetInCents - spentInCents

    val usageRatio: Float
        get() = if (budgetInCents > 0L) {
            spentInCents.toFloat() / budgetInCents.toFloat()
        } else {
            0f
        }

    val usagePercent: Float
        get() = usageRatio * 100f

    val alertLevel: BudgetAlertLevel
        get() = when {
            !hasBudget -> BudgetAlertLevel.NONE
            spentInCents >= budgetInCents -> BudgetAlertLevel.EXCEEDED
            usagePercent >= warningThresholdPercent -> BudgetAlertLevel.WARNING
            else -> BudgetAlertLevel.SAFE
        }

    val totalDaysInMonth: Int
        get() = yearMonth.lengthOfMonth()

    private val currentYearMonth: YearMonth
        get() = YearMonth.from(referenceDate)

    val isCurrentMonth: Boolean
        get() = yearMonth == currentYearMonth

    val isPastMonth: Boolean
        get() = yearMonth.isBefore(currentYearMonth)

    val isFutureMonth: Boolean
        get() = yearMonth.isAfter(currentYearMonth)

    val elapsedDays: Int
        get() = when {
            isPastMonth -> totalDaysInMonth
            isCurrentMonth -> referenceDate.dayOfMonth
            else -> 0
        }

    val remainingDays: Int
        get() = when {
            isPastMonth -> 0
            isCurrentMonth -> (totalDaysInMonth - referenceDate.dayOfMonth + 1).coerceAtLeast(1)
            else -> totalDaysInMonth
        }

    val dailyAverageSpentInCents: Long
        get() = when {
            spentInCents <= 0L -> 0L
            isFutureMonth -> divideRoundHalfUp(spentInCents, totalDaysInMonth)
            else -> divideRoundHalfUp(spentInCents, elapsedDays.coerceAtLeast(1))
        }

    val remainingDailyAvailableInCents: Long?
        get() = when {
            !hasBudget || isPastMonth || remainingDays <= 0 -> null
            else -> divideRoundHalfUp(remainingInCents.coerceAtLeast(0L), remainingDays)
        }

    val plannedDailyBudgetInCents: Long?
        get() = if (hasBudget) divideRoundHalfUp(budgetInCents, totalDaysInMonth) else null

    private fun divideRoundHalfUp(value: Long, divisor: Int): Long {
        if (divisor <= 0 || value <= 0L) return 0L
        val d = divisor.toLong()
        return (value + d / 2L) / d
    }
}

class BudgetPreferences(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    fun getWarningThreshold(): Int {
        return prefs.getInt(KEY_WARNING_THRESHOLD, DEFAULT_WARNING_THRESHOLD).coerceIn(50, 99)
    }

    fun getBudgetConfig(month: YearMonth): BudgetConfig {
        val monthKey = monthKey(month)
        val threshold = getWarningThreshold()
        return if (prefs.contains(monthKey)) {
            BudgetConfig(
                budgetInCents = prefs.getLong(monthKey, 0L),
                warningThresholdPercent = threshold,
                isCustomForMonth = true
            )
        } else {
            BudgetConfig(
                budgetInCents = prefs.getLong(KEY_DEFAULT_BUDGET, 0L),
                warningThresholdPercent = threshold,
                isCustomForMonth = false
            )
        }
    }

    fun saveBudget(
        month: YearMonth,
        budgetInCents: Long,
        warningThresholdPercent: Int,
        applyAsDefault: Boolean
    ) {
        val editor = prefs.edit()
        editor.putInt(KEY_WARNING_THRESHOLD, warningThresholdPercent.coerceIn(50, 99))
        if (applyAsDefault) {
            editor.putLong(KEY_DEFAULT_BUDGET, budgetInCents)
            editor.remove(monthKey(month))
        } else {
            editor.putLong(monthKey(month), budgetInCents)
        }
        editor.apply()
    }

    fun clearBudget(month: YearMonth, clearDefault: Boolean) {
        val editor = prefs.edit()
        editor.remove(monthKey(month))
        if (clearDefault) {
            editor.remove(KEY_DEFAULT_BUDGET)
        } else if (prefs.getLong(KEY_DEFAULT_BUDGET, 0L) > 0L) {
            editor.putLong(monthKey(month), 0L)
        }
        editor.apply()
    }

    // ---- 分类独立预算（按月自动套用） ----

    fun getCategoryBudgets(): Map<String, Long> {
        val raw = prefs.getString(KEY_CATEGORY_BUDGETS_JSON, null) ?: return emptyMap()
        return try {
            val obj = JSONObject(raw)
            val result = linkedMapOf<String, Long>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val cat = keys.next()
                val cents = obj.optLong(cat, 0L)
                if (cat.isNotBlank() && cents > 0L) {
                    result[cat] = cents
                }
            }
            result
        } catch (_: Exception) {
            emptyMap()
        }
    }

    fun setCategoryBudget(category: String, budgetInCents: Long) {
        val name = category.trim()
        if (name.isEmpty()) return
        val map = getCategoryBudgets().toMutableMap()
        if (budgetInCents <= 0L) {
            map.remove(name)
        } else {
            map[name] = budgetInCents
        }
        saveCategoryBudgetsMap(map)
    }

    fun removeCategoryBudget(category: String) {
        val map = getCategoryBudgets().toMutableMap()
        map.remove(category.trim())
        saveCategoryBudgetsMap(map)
    }

    private fun saveCategoryBudgetsMap(map: Map<String, Long>) {
        val obj = JSONObject()
        map.forEach { (k, v) ->
            if (k.isNotBlank() && v > 0L) {
                obj.put(k, v)
            }
        }
        prefs.edit().putString(KEY_CATEGORY_BUDGETS_JSON, obj.toString()).apply()
    }

    // ---- 备份与恢复快照 ----

    fun exportSnapshot(): BudgetBackupSnapshot {
        val overrides = linkedMapOf<String, Long>()
        prefs.all.forEach { (k, v) ->
            if (k.startsWith(MONTH_PREFIX) && v is Long) {
                overrides[k.removePrefix(MONTH_PREFIX)] = v
            }
        }
        return BudgetBackupSnapshot(
            defaultBudgetInCents = prefs.getLong(KEY_DEFAULT_BUDGET, 0L),
            warningThresholdPercent = getWarningThreshold(),
            monthOverrides = overrides,
            categoryBudgets = getCategoryBudgets()
        )
    }

    fun restoreSnapshot(snapshot: BudgetBackupSnapshot) {
        val editor = prefs.edit()
        editor.clear()
        if (snapshot.defaultBudgetInCents > 0L) {
            editor.putLong(KEY_DEFAULT_BUDGET, snapshot.defaultBudgetInCents)
        }
        editor.putInt(KEY_WARNING_THRESHOLD, snapshot.warningThresholdPercent.coerceIn(50, 99))
        snapshot.monthOverrides.forEach { (ym, cents) ->
            if (ym.isNotBlank()) {
                editor.putLong(MONTH_PREFIX + ym, cents)
            }
        }
        val catObj = JSONObject()
        snapshot.categoryBudgets.forEach { (k, v) ->
            if (k.isNotBlank() && v > 0L) {
                catObj.put(k, v)
            }
        }
        editor.putString(KEY_CATEGORY_BUDGETS_JSON, catObj.toString())
        editor.apply()
    }

    private fun monthKey(month: YearMonth): String = "$MONTH_PREFIX$month"

    companion object {
        private const val PREFS_NAME = "pocket_ledger_budget_prefs"
        private const val KEY_DEFAULT_BUDGET = "default_monthly_budget_cents"
        private const val KEY_WARNING_THRESHOLD = "warning_threshold_percent"
        private const val KEY_CATEGORY_BUDGETS_JSON = "category_budgets_json"
        private const val MONTH_PREFIX = "month_budget_"
        const val DEFAULT_WARNING_THRESHOLD = 80
    }
}
