package com.pocketledger.app.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.pocketledger.app.data.AppDatabase
import com.pocketledger.app.data.BudgetAlertLevel
import com.pocketledger.app.data.BudgetAlertPayload
import com.pocketledger.app.data.BudgetPreferences
import com.pocketledger.app.data.BudgetSummary
import com.pocketledger.app.data.CategoryBudgetStatus
import com.pocketledger.app.data.CategoryPreferences
import com.pocketledger.app.data.CategoryTotal
import com.pocketledger.app.data.ThemeMode
import com.pocketledger.app.data.ThemePreferences
import com.pocketledger.app.data.TransactionEntity
import com.pocketledger.app.export.BackupManager
import com.pocketledger.app.export.RestoreResult
import com.pocketledger.app.widget.LedgerWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

@OptIn(ExperimentalCoroutinesApi::class)
class LedgerViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val dao = AppDatabase.getInstance(application).transactionDao()
    private val budgetPrefs = BudgetPreferences(application)
    private val categoryPrefs = CategoryPreferences(application)
    private val themePrefs = ThemePreferences(application)

    private val _selectedDate = MutableStateFlow(LocalDate.now())
    val selectedDate: StateFlow<LocalDate> = _selectedDate.asStateFlow()

    private val _selectedMonth = MutableStateFlow(YearMonth.now())
    val selectedMonth: StateFlow<YearMonth> = _selectedMonth.asStateFlow()

    private val _budgetRevision = MutableStateFlow(0)

    private val _expenseCategories = MutableStateFlow(categoryPrefs.getExpenseCategories())
    val expenseCategories: StateFlow<List<String>> = _expenseCategories.asStateFlow()

    private val _incomeCategories = MutableStateFlow(categoryPrefs.getIncomeCategories())
    val incomeCategories: StateFlow<List<String>> = _incomeCategories.asStateFlow()

    private val _themeMode = MutableStateFlow(themePrefs.getThemeMode())
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _pendingBudgetAlert = MutableStateFlow<BudgetAlertPayload?>(null)
    val pendingBudgetAlert: StateFlow<BudgetAlertPayload?> = _pendingBudgetAlert.asStateFlow()

    val allTransactions: StateFlow<List<TransactionEntity>> = dao.getAllTransactions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val dailyTransactions: StateFlow<List<TransactionEntity>> = _selectedDate
        .flatMapLatest { date ->
            val (start, end) = date.dayRangeMillis()
            dao.getTransactionsBetween(start, end)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val monthlyTransactions: StateFlow<List<TransactionEntity>> = _selectedMonth
        .flatMapLatest { month ->
            val (start, end) = month.monthRangeMillis()
            dao.getTransactionsBetween(start, end)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val monthlyExpenseByCategory: StateFlow<List<CategoryTotal>> = _selectedMonth
        .flatMapLatest { month ->
            val (start, end) = month.monthRangeMillis()
            dao.getCategoryTotals(TransactionEntity.TYPE_EXPENSE, start, end)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val monthlyIncomeByCategory: StateFlow<List<CategoryTotal>> = _selectedMonth
        .flatMapLatest { month ->
            val (start, end) = month.monthRangeMillis()
            dao.getCategoryTotals(TransactionEntity.TYPE_INCOME, start, end)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val monthlyBudgetSummary: StateFlow<BudgetSummary> = combine(
        _selectedMonth,
        monthlyTransactions,
        _budgetRevision
    ) { month, transactions, _ ->
        val config = budgetPrefs.getBudgetConfig(month)
        val spent = transactions.filter { it.isExpense }.sumOf { it.amountInCents }
        BudgetSummary(
            yearMonth = month,
            budgetInCents = config.budgetInCents,
            spentInCents = spent,
            warningThresholdPercent = config.warningThresholdPercent,
            isCustomForMonth = config.isCustomForMonth,
            referenceDate = LocalDate.now()
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        BudgetSummary(
            yearMonth = YearMonth.now(),
            budgetInCents = 0L,
            spentInCents = 0L,
            warningThresholdPercent = BudgetPreferences.DEFAULT_WARNING_THRESHOLD,
            isCustomForMonth = false
        )
    )

    val monthlyCategoryBudgetStatuses: StateFlow<List<CategoryBudgetStatus>> = combine(
        monthlyExpenseByCategory,
        _budgetRevision
    ) { categoryTotals, _ ->
        val limits = budgetPrefs.getCategoryBudgets()
        val threshold = budgetPrefs.getWarningThreshold()
        val spentMap = categoryTotals.associate { it.category to it.totalCents }
        limits.map { (cat, limitCents) ->
            CategoryBudgetStatus(
                category = cat,
                budgetInCents = limitCents,
                spentInCents = spentMap[cat] ?: 0L,
                warningThresholdPercent = threshold
            )
        }.sortedByDescending { it.usageRatio }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val selectedDateMonthTransactions = _selectedDate
        .map { YearMonth.from(it) }
        .flatMapLatest { month ->
            val (start, end) = month.monthRangeMillis()
            dao.getTransactionsBetween(start, end).map { month to it }
        }

    val dailyMonthBudgetSummary: StateFlow<BudgetSummary> = combine(
        selectedDateMonthTransactions,
        _budgetRevision
    ) { (month, transactions), _ ->
        val config = budgetPrefs.getBudgetConfig(month)
        val spent = transactions.filter { it.isExpense }.sumOf { it.amountInCents }
        BudgetSummary(
            yearMonth = month,
            budgetInCents = config.budgetInCents,
            spentInCents = spent,
            warningThresholdPercent = config.warningThresholdPercent,
            isCustomForMonth = config.isCustomForMonth,
            referenceDate = LocalDate.now()
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        BudgetSummary(
            yearMonth = YearMonth.now(),
            budgetInCents = 0L,
            spentInCents = 0L,
            warningThresholdPercent = BudgetPreferences.DEFAULT_WARNING_THRESHOLD,
            isCustomForMonth = false
        )
    )

    // ---- 日期与月份切换 ----

    fun selectDate(date: LocalDate) {
        _selectedDate.value = date
    }

    fun shiftDate(days: Long) {
        _selectedDate.value = _selectedDate.value.plusDays(days)
    }

    fun selectToday() {
        _selectedDate.value = LocalDate.now()
    }

    fun shiftMonth(months: Long) {
        _selectedMonth.value = _selectedMonth.value.plusMonths(months)
    }

    fun selectCurrentMonth() {
        _selectedMonth.value = YearMonth.now()
    }

    // ---- 主题模式 ----

    fun setThemeMode(mode: ThemeMode) {
        themePrefs.setThemeMode(mode)
        _themeMode.value = mode
    }

    // ---- 自定义分类管理 ----

    fun addCategory(type: String, name: String): Boolean {
        val ok = categoryPrefs.addCategory(type, name)
        if (ok) {
            refreshCategoryState()
        }
        return ok
    }

    fun removeCategory(type: String, name: String): Boolean {
        val ok = categoryPrefs.removeCategory(type, name)
        if (ok) {
            refreshCategoryState()
        }
        return ok
    }

    fun resetCategories(type: String) {
        categoryPrefs.resetToDefaults(type)
        refreshCategoryState()
    }

    private fun refreshCategoryState() {
        _expenseCategories.value = categoryPrefs.getExpenseCategories()
        _incomeCategories.value = categoryPrefs.getIncomeCategories()
    }

    // ---- 月度总预算与分类独立预算 ----

    fun saveMonthlyBudget(
        month: YearMonth,
        budgetInCents: Long,
        warningThresholdPercent: Int,
        applyAsDefault: Boolean
    ) {
        budgetPrefs.saveBudget(month, budgetInCents, warningThresholdPercent, applyAsDefault)
        _budgetRevision.value += 1
        LedgerWidgetProvider.refreshAll(appContext)
    }

    fun clearMonthlyBudget(month: YearMonth, clearDefault: Boolean) {
        budgetPrefs.clearBudget(month, clearDefault)
        _budgetRevision.value += 1
        LedgerWidgetProvider.refreshAll(appContext)
    }

    fun saveCategoryBudget(category: String, budgetInCents: Long) {
        budgetPrefs.setCategoryBudget(category, budgetInCents)
        _budgetRevision.value += 1
    }

    fun removeCategoryBudget(category: String) {
        budgetPrefs.removeCategoryBudget(category)
        _budgetRevision.value += 1
    }

    fun dismissBudgetAlert() {
        _pendingBudgetAlert.value = null
    }

    // ---- 账单增删改 ----

    fun saveTransaction(
        existingId: Long,
        type: String,
        amountInCents: Long,
        category: String,
        note: String,
        timestamp: Long
    ) {
        viewModelScope.launch {
            val cleanCategory = category.trim()
            val entity = TransactionEntity(
                id = existingId,
                type = type,
                amountInCents = amountInCents,
                category = cleanCategory,
                note = note.trim(),
                timestamp = timestamp
            )
            if (existingId == 0L) {
                dao.insert(entity)
            } else {
                dao.update(entity)
            }

            LedgerWidgetProvider.refreshAll(appContext)

            if (type == TransactionEntity.TYPE_EXPENSE) {
                checkBudgetAlertsAfterExpense(cleanCategory, timestamp)
            }
        }
    }

    fun deleteTransaction(transaction: TransactionEntity) {
        viewModelScope.launch {
            dao.delete(transaction)
            LedgerWidgetProvider.refreshAll(appContext)
        }
    }

    // ---- 数据备份与恢复 ----

    suspend fun exportJsonBackup(uri: Uri): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            BackupManager.exportJsonBackup(
                context = appContext,
                uri = uri,
                dao = dao,
                budgetPrefs = budgetPrefs,
                categoryPrefs = categoryPrefs,
                themePrefs = themePrefs
            )
        }
    }

    suspend fun importJsonBackup(uri: Uri, replaceExisting: Boolean): Result<RestoreResult> =
        withContext(Dispatchers.IO) {
            runCatching {
                val res = BackupManager.importJsonBackup(
                    context = appContext,
                    uri = uri,
                    dao = dao,
                    budgetPrefs = budgetPrefs,
                    categoryPrefs = categoryPrefs,
                    themePrefs = themePrefs,
                    replaceExisting = replaceExisting
                )
                refreshCategoryState()
                _themeMode.value = themePrefs.getThemeMode()
                _budgetRevision.value += 1
                LedgerWidgetProvider.refreshAll(appContext)
                res
            }
        }

    suspend fun exportCsv(uri: Uri): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            BackupManager.exportCsv(appContext, uri, dao)
        }
    }

    private suspend fun checkBudgetAlertsAfterExpense(category: String, timestamp: Long) {
        val month = YearMonth.from(
            Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()).toLocalDate()
        )
        val (start, end) = month.monthRangeMillis()
        val threshold = budgetPrefs.getWarningThreshold()

        var triggeredMonth: BudgetSummary? = null
        val config = budgetPrefs.getBudgetConfig(month)
        if (config.budgetInCents > 0L) {
            val totalExpense = dao.getTotalAmountBetween(TransactionEntity.TYPE_EXPENSE, start, end)
            val summary = BudgetSummary(
                yearMonth = month,
                budgetInCents = config.budgetInCents,
                spentInCents = totalExpense,
                warningThresholdPercent = config.warningThresholdPercent,
                isCustomForMonth = config.isCustomForMonth,
                referenceDate = LocalDate.now()
            )
            if (summary.alertLevel == BudgetAlertLevel.WARNING || summary.alertLevel == BudgetAlertLevel.EXCEEDED) {
                triggeredMonth = summary
            }
        }

        var triggeredCategory: CategoryBudgetStatus? = null
        val catLimit = budgetPrefs.getCategoryBudgets()[category]
        if (catLimit != null && catLimit > 0L) {
            val catSpent = dao.getCategoryTotalAmountBetween(
                type = TransactionEntity.TYPE_EXPENSE,
                category = category,
                startTime = start,
                endTime = end
            )
            val catStatus = CategoryBudgetStatus(
                category = category,
                budgetInCents = catLimit,
                spentInCents = catSpent,
                warningThresholdPercent = threshold
            )
            if (catStatus.alertLevel == BudgetAlertLevel.WARNING || catStatus.alertLevel == BudgetAlertLevel.EXCEEDED) {
                triggeredCategory = catStatus
            }
        }

        if (triggeredMonth != null || triggeredCategory != null) {
            _pendingBudgetAlert.value = BudgetAlertPayload(
                monthSummary = triggeredMonth,
                categoryAlert = triggeredCategory
            )
        }
    }

    private fun LocalDate.dayRangeMillis(): Pair<Long, Long> {
        val zone = ZoneId.systemDefault()
        val start = atStartOfDay(zone).toInstant().toEpochMilli()
        val end = plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        return start to end
    }

    private fun YearMonth.monthRangeMillis(): Pair<Long, Long> {
        val zone = ZoneId.systemDefault()
        val start = atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val end = plusMonths(1).atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
        return start to end
    }
}
