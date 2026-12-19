package com.pocketledger.app.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.pocketledger.app.data.AppCurrency
import com.pocketledger.app.data.AppDatabase
import com.pocketledger.app.data.AppLanguage
import com.pocketledger.app.data.BillFilterPreferences
import com.pocketledger.app.data.BillingCycleConfig
import com.pocketledger.app.data.BillingPeriod
import com.pocketledger.app.data.BudgetAlertLevel
import com.pocketledger.app.data.BudgetAlertPayload
import com.pocketledger.app.data.BudgetPreferences
import com.pocketledger.app.data.BudgetSummary
import com.pocketledger.app.data.CategoryBudgetStatus
import com.pocketledger.app.data.CategoryPreferences
import com.pocketledger.app.data.CategoryTotal
import com.pocketledger.app.data.DueRecurringOccurrence
import com.pocketledger.app.data.LocalizationPreferences
import com.pocketledger.app.data.RecurringBill
import com.pocketledger.app.data.RecurringBillPreferences
import com.pocketledger.app.data.RecurringSchedule
import com.pocketledger.app.data.ThemeMode
import com.pocketledger.app.data.ThemePreferences
import com.pocketledger.app.data.TransactionEntity
import com.pocketledger.app.export.BackupManager
import com.pocketledger.app.export.RestoreResult
import com.pocketledger.app.ocr.BillDuplicateDetector
import com.pocketledger.app.ocr.BillFilterConfig
import com.pocketledger.app.ocr.BillOcrEngine
import com.pocketledger.app.ocr.BillOcrParser
import com.pocketledger.app.ocr.BillRecognitionBatchResult
import com.pocketledger.app.ocr.BillRecognitionUiState
import com.pocketledger.app.ocr.BillTransferFilter
import com.pocketledger.app.ocr.CategoryAssignMode
import com.pocketledger.app.ocr.RecognizedBillItem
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
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

@OptIn(ExperimentalCoroutinesApi::class)
class LedgerViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val dao = AppDatabase.getInstance(application).transactionDao()
    private val budgetPrefs = BudgetPreferences(application)
    private val categoryPrefs = CategoryPreferences(application)
    private val themePrefs = ThemePreferences(application)
    private val localizationPrefs = LocalizationPreferences(application)
    private val recurringPrefs = RecurringBillPreferences(application)
    private val billFilterPrefs = BillFilterPreferences(application)

    private val _recurringBills = MutableStateFlow(recurringPrefs.getAll())
    val recurringBills: StateFlow<List<RecurringBill>> = _recurringBills.asStateFlow()

    private val _pendingRecurringConfirmations = MutableStateFlow<List<DueRecurringOccurrence>>(emptyList())
    val pendingRecurringConfirmations: StateFlow<List<DueRecurringOccurrence>> =
        _pendingRecurringConfirmations.asStateFlow()

    private val _autoPostNotice = MutableStateFlow<Int?>(null)
    val autoPostNotice: StateFlow<Int?> = _autoPostNotice.asStateFlow()

    private val _billingCycleConfig = MutableStateFlow(budgetPrefs.getBillingCycleConfig())
    val billingCycleConfig: StateFlow<BillingCycleConfig> = _billingCycleConfig.asStateFlow()

    private val _selectedDate = MutableStateFlow(LocalDate.now())
    val selectedDate: StateFlow<LocalDate> = _selectedDate.asStateFlow()

    private val _selectedWeekStart = MutableStateFlow(
        LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    )
    val selectedWeekStart: StateFlow<LocalDate> = _selectedWeekStart.asStateFlow()

    private val _selectedMonth = MutableStateFlow(
        BillingPeriod.containing(
            LocalDate.now(),
            budgetPrefs.getBillingCycleConfig().effectiveStartDay
        ).anchorMonth
    )
    val selectedMonth: StateFlow<YearMonth> = _selectedMonth.asStateFlow()

    private val _budgetRevision = MutableStateFlow(0)

    private val _expenseCategories = MutableStateFlow(categoryPrefs.getExpenseCategories())
    val expenseCategories: StateFlow<List<String>> = _expenseCategories.asStateFlow()

    private val _incomeCategories = MutableStateFlow(categoryPrefs.getIncomeCategories())
    val incomeCategories: StateFlow<List<String>> = _incomeCategories.asStateFlow()

    private val _themeMode = MutableStateFlow(themePrefs.getThemeMode())
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _appLanguage = MutableStateFlow(localizationPrefs.getLanguage())
    val appLanguage: StateFlow<AppLanguage> = _appLanguage.asStateFlow()

    private val _appCurrency = MutableStateFlow(localizationPrefs.getCurrency())
    val appCurrency: StateFlow<AppCurrency> = _appCurrency.asStateFlow()

    private val _pendingBudgetAlert = MutableStateFlow<BudgetAlertPayload?>(null)
    val pendingBudgetAlert: StateFlow<BudgetAlertPayload?> = _pendingBudgetAlert.asStateFlow()

    private val _billRecognitionState = MutableStateFlow(BillRecognitionUiState())
    val billRecognitionState: StateFlow<BillRecognitionUiState> = _billRecognitionState.asStateFlow()

    private val _billFilterConfig = MutableStateFlow(billFilterPrefs.getConfig())
    val billFilterConfig: StateFlow<BillFilterConfig> = _billFilterConfig.asStateFlow()

    init {
        Formatters.apply(_appLanguage.value.resolve(), _appCurrency.value)
        processDueRecurringBills()
    }

    val selectedPeriod: StateFlow<BillingPeriod> = combine(
        _selectedMonth,
        _billingCycleConfig
    ) { anchor, cycle ->
        BillingPeriod(anchor, cycle.effectiveStartDay)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        BillingPeriod.containing(
            LocalDate.now(),
            budgetPrefs.getBillingCycleConfig().effectiveStartDay
        )
    )

    val allTransactions: StateFlow<List<TransactionEntity>> = dao.getAllTransactions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // ---- 日账单明细与分类总和 ----

    val dailyTransactions: StateFlow<List<TransactionEntity>> = _selectedDate
        .flatMapLatest { date ->
            val (start, end) = date.dayRangeMillis()
            dao.getTransactionsBetween(start, end)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val dailyExpenseByCategory: StateFlow<List<CategoryTotal>> = _selectedDate
        .flatMapLatest { date ->
            val (start, end) = date.dayRangeMillis()
            dao.getCategoryTotals(TransactionEntity.TYPE_EXPENSE, start, end)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val dailyIncomeByCategory: StateFlow<List<CategoryTotal>> = _selectedDate
        .flatMapLatest { date ->
            val (start, end) = date.dayRangeMillis()
            dao.getCategoryTotals(TransactionEntity.TYPE_INCOME, start, end)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // ---- 周账单明细与分类总和 ----

    val weeklyTransactions: StateFlow<List<TransactionEntity>> = _selectedWeekStart
        .flatMapLatest { weekStart ->
            val (start, end) = weekStart.weekRangeMillis()
            dao.getTransactionsBetween(start, end)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val weeklyExpenseByCategory: StateFlow<List<CategoryTotal>> = _selectedWeekStart
        .flatMapLatest { weekStart ->
            val (start, end) = weekStart.weekRangeMillis()
            dao.getCategoryTotals(TransactionEntity.TYPE_EXPENSE, start, end)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val weeklyIncomeByCategory: StateFlow<List<CategoryTotal>> = _selectedWeekStart
        .flatMapLatest { weekStart ->
            val (start, end) = weekStart.weekRangeMillis()
            dao.getCategoryTotals(TransactionEntity.TYPE_INCOME, start, end)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // ---- 月/账期明细与分类总和 ----

    val monthlyTransactions: StateFlow<List<TransactionEntity>> = selectedPeriod
        .flatMapLatest { period ->
            val (start, end) = period.rangeMillis()
            dao.getTransactionsBetween(start, end)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val monthlyExpenseByCategory: StateFlow<List<CategoryTotal>> = selectedPeriod
        .flatMapLatest { period ->
            val (start, end) = period.rangeMillis()
            dao.getCategoryTotals(TransactionEntity.TYPE_EXPENSE, start, end)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val monthlyIncomeByCategory: StateFlow<List<CategoryTotal>> = selectedPeriod
        .flatMapLatest { period ->
            val (start, end) = period.rangeMillis()
            dao.getCategoryTotals(TransactionEntity.TYPE_INCOME, start, end)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val monthlyBudgetSummary: StateFlow<BudgetSummary> = combine(
        selectedPeriod,
        monthlyTransactions,
        _budgetRevision
    ) { period, transactions, _ ->
        val config = budgetPrefs.getBudgetConfig(period.anchorMonth)
        val spent = transactions.filter { it.isExpense }.sumOf { it.amountInCents }
        BudgetSummary(
            period = period,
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
            period = BillingPeriod.containing(
                LocalDate.now(),
                budgetPrefs.getBillingCycleConfig().effectiveStartDay
            ),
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

    private val selectedDatePeriodTransactions = combine(
        _selectedDate,
        _billingCycleConfig
    ) { date, cycle ->
        BillingPeriod.containing(date, cycle.effectiveStartDay)
    }.flatMapLatest { period ->
        val (start, end) = period.rangeMillis()
        dao.getTransactionsBetween(start, end).map { period to it }
    }

    val dailyMonthBudgetSummary: StateFlow<BudgetSummary> = combine(
        selectedDatePeriodTransactions,
        _budgetRevision
    ) { (period, transactions), _ ->
        val config = budgetPrefs.getBudgetConfig(period.anchorMonth)
        val spent = transactions.filter { it.isExpense }.sumOf { it.amountInCents }
        BudgetSummary(
            period = period,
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
            period = BillingPeriod.containing(
                LocalDate.now(),
                budgetPrefs.getBillingCycleConfig().effectiveStartDay
            ),
            budgetInCents = 0L,
            spentInCents = 0L,
            warningThresholdPercent = BudgetPreferences.DEFAULT_WARNING_THRESHOLD,
            isCustomForMonth = false
        )
    )

    // ---- 周期性固定账单 ----

    fun processDueRecurringBills() {
        viewModelScope.launch {
            val today = LocalDate.now()
            val zone = ZoneId.systemDefault()
            val currentList = recurringPrefs.getAll().toMutableList()
            val pendingManual = mutableListOf<DueRecurringOccurrence>()
            var autoPostedCount = 0
            var changed = false

            for (idx in currentList.indices) {
                val bill = currentList[idx]
                if (!bill.enabled) continue

                var dueDate = bill.nextDueDate
                if (bill.autoPost) {
                    var safety = 0
                    while (!dueDate.isAfter(today) && safety < 12) {
                        val ts = LocalDateTime.of(dueDate, LocalTime.of(9, 0))
                            .atZone(zone)
                            .toInstant()
                            .toEpochMilli()
                        dao.insert(
                            TransactionEntity(
                                id = 0L,
                                type = bill.type,
                                amountInCents = bill.amountInCents,
                                category = bill.category,
                                note = bill.note.ifBlank { bill.title },
                                timestamp = ts
                            )
                        )
                        autoPostedCount++
                        dueDate = RecurringSchedule.nextAfter(dueDate, bill.frequency, bill.dayOfPeriod)
                        safety++
                        changed = true
                    }
                    if (safety > 0) {
                        currentList[idx] = bill.copy(nextDueDateEpochDay = dueDate.toEpochDay())
                    }
                } else {
                    if (!dueDate.isAfter(today)) {
                        pendingManual.add(DueRecurringOccurrence(bill = bill, dueDate = dueDate))
                    }
                }
            }

            if (changed) {
                recurringPrefs.saveAll(currentList)
                _recurringBills.value = currentList
                LedgerWidgetProvider.refreshAll(appContext)
            }
            if (autoPostedCount > 0) {
                _autoPostNotice.value = autoPostedCount
            }
            _pendingRecurringConfirmations.value = pendingManual
        }
    }

    fun consumeAutoPostNotice() {
        _autoPostNotice.value = null
    }

    fun upsertRecurringBill(bill: RecurringBill) {
        recurringPrefs.upsert(bill)
        _recurringBills.value = recurringPrefs.getAll()
        processDueRecurringBills()
    }

    fun deleteRecurringBill(id: String) {
        recurringPrefs.delete(id)
        _recurringBills.value = recurringPrefs.getAll()
        _pendingRecurringConfirmations.value = _pendingRecurringConfirmations.value
            .filterNot { it.bill.id == id }
    }

    fun confirmRecurringOccurrence(occurrence: DueRecurringOccurrence) {
        viewModelScope.launch {
            val zone = ZoneId.systemDefault()
            val bill = occurrence.bill
            val ts = LocalDateTime.of(occurrence.dueDate, LocalTime.now())
                .atZone(zone)
                .toInstant()
                .toEpochMilli()
            dao.insert(
                TransactionEntity(
                    id = 0L,
                    type = bill.type,
                    amountInCents = bill.amountInCents,
                    category = bill.category,
                    note = bill.note.ifBlank { bill.title },
                    timestamp = ts
                )
            )
            val nextDue = RecurringSchedule.nextAfter(
                occurrence.dueDate,
                bill.frequency,
                bill.dayOfPeriod
            )
            recurringPrefs.upsert(bill.copy(nextDueDateEpochDay = nextDue.toEpochDay()))
            _recurringBills.value = recurringPrefs.getAll()
            LedgerWidgetProvider.refreshAll(appContext)
            if (bill.isExpense) {
                checkBudgetAlertsAfterExpense(bill.category, ts)
            }
            processDueRecurringBills()
        }
    }

    fun skipRecurringOccurrence(occurrence: DueRecurringOccurrence) {
        val bill = occurrence.bill
        val nextDue = RecurringSchedule.nextAfter(
            occurrence.dueDate,
            bill.frequency,
            bill.dayOfPeriod
        )
        recurringPrefs.upsert(bill.copy(nextDueDateEpochDay = nextDue.toEpochDay()))
        _recurringBills.value = recurringPrefs.getAll()
        processDueRecurringBills()
    }

    fun confirmAllPendingRecurring() {
        viewModelScope.launch {
            val list = _pendingRecurringConfirmations.value.toList()
            val zone = ZoneId.systemDefault()
            list.forEach { occ ->
                val bill = occ.bill
                val ts = LocalDateTime.of(occ.dueDate, LocalTime.now())
                    .atZone(zone)
                    .toInstant()
                    .toEpochMilli()
                dao.insert(
                    TransactionEntity(
                        id = 0L,
                        type = bill.type,
                        amountInCents = bill.amountInCents,
                        category = bill.category,
                        note = bill.note.ifBlank { bill.title },
                        timestamp = ts
                    )
                )
                val nextDue = RecurringSchedule.nextAfter(
                    occ.dueDate,
                    bill.frequency,
                    bill.dayOfPeriod
                )
                recurringPrefs.upsert(bill.copy(nextDueDateEpochDay = nextDue.toEpochDay()))
            }
            _recurringBills.value = recurringPrefs.getAll()
            LedgerWidgetProvider.refreshAll(appContext)
            processDueRecurringBills()
        }
    }

    fun postRecurringBillNow(bill: RecurringBill) {
        saveTransaction(
            existingId = 0L,
            type = bill.type,
            amountInCents = bill.amountInCents,
            category = bill.category,
            note = bill.note.ifBlank { bill.title },
            timestamp = System.currentTimeMillis()
        )
    }

    // ---- 日期、周与账期切换 ----

    fun selectDate(date: LocalDate) {
        _selectedDate.value = date
    }

    fun shiftDate(days: Long) {
        _selectedDate.value = _selectedDate.value.plusDays(days)
    }

    fun selectToday() {
        _selectedDate.value = LocalDate.now()
    }

    fun shiftWeek(weeks: Long) {
        _selectedWeekStart.value = _selectedWeekStart.value.plusWeeks(weeks)
    }

    fun selectCurrentWeek() {
        _selectedWeekStart.value = LocalDate.now()
            .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    }

    fun shiftMonth(months: Long) {
        _selectedMonth.value = _selectedMonth.value.plusMonths(months)
    }

    fun selectCurrentMonth() {
        val startDay = _billingCycleConfig.value.effectiveStartDay
        _selectedMonth.value = BillingPeriod.containing(LocalDate.now(), startDay).anchorMonth
    }

    fun saveBillingCycle(isCustomCycle: Boolean, customStartDay: Int) {
        budgetPrefs.saveBillingCycleConfig(isCustomCycle, customStartDay)
        val updated = budgetPrefs.getBillingCycleConfig()
        _billingCycleConfig.value = updated
        _selectedMonth.value = BillingPeriod.containing(
            LocalDate.now(),
            updated.effectiveStartDay
        ).anchorMonth
        _budgetRevision.value += 1
        LedgerWidgetProvider.refreshAll(appContext)
    }

    // ---- 主题模式 ----

    fun setThemeMode(mode: ThemeMode) {
        themePrefs.setThemeMode(mode)
        _themeMode.value = mode
    }

    // ---- 语言与货币设置 ----

    fun setAppLanguage(language: AppLanguage) {
        localizationPrefs.setLanguage(language)
        _appLanguage.value = language
        Formatters.apply(language.resolve(), _appCurrency.value)
        LedgerWidgetProvider.refreshAll(appContext)
    }

    fun setAppCurrency(currency: AppCurrency) {
        localizationPrefs.setCurrency(currency)
        _appCurrency.value = currency
        Formatters.apply(_appLanguage.value.resolve(), currency)
        LedgerWidgetProvider.refreshAll(appContext)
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

    // ---- 账期总预算与分类独立预算 ----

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

    // ---- 支付宝 / 微信账单截图离线识别导入 ----

    fun recognizeBillImages(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _billRecognitionState.value = BillRecognitionUiState(
                isProcessing = true,
                progressCurrent = 0,
                progressTotal = uris.size,
                result = null,
                errorMessage = null
            )

            try {
                val expCats = _expenseCategories.value
                val incCats = _incomeCategories.value
                val activeFilterConfig = _billFilterConfig.value

                val (batchResult, errorMsg) = withContext(Dispatchers.IO) {
                    val ocrResults = BillOcrEngine.recognizeBatch(
                        context = appContext,
                        uris = uris,
                        onProgress = { current, total ->
                            _billRecognitionState.value = _billRecognitionState.value.copy(
                                isProcessing = true,
                                progressCurrent = current,
                                progressTotal = total
                            )
                        }
                    )

                    val allParsed = mutableListOf<RecognizedBillItem>()
                    var failedCount = 0
                    ocrResults.forEachIndexed { idx, res ->
                        res.onSuccess { (lines, meta) ->
                            val parsed = BillOcrParser.parseOcrLines(
                                lines = lines,
                                imageWidth = meta.width,
                                imageHeight = meta.height,
                                fallbackDate = meta.fallbackDate,
                                expenseCategories = expCats,
                                incomeCategories = incCats,
                                filterConfig = activeFilterConfig,
                                sourceImageIndex = idx
                            )
                            allParsed.addAll(parsed.items)
                        }.onFailure {
                            failedCount++
                        }
                    }

                    val existingInWindow = if (allParsed.isNotEmpty()) {
                        val minTs = allParsed.minOf { it.timestamp } - 86_400_000L
                        val maxTs = allParsed.maxOf { it.timestamp } + 86_400_000L
                        dao.getTransactionsBetweenOnce(minTs, maxTs)
                    } else {
                        emptyList()
                    }

                    val detected = BillDuplicateDetector.deduplicateBatchAndMarkExisting(
                        parsedItems = allParsed,
                        existingTransactions = existingInWindow
                    )

                    BillRecognitionBatchResult(
                        activeItems = detected.activeItems,
                        filteredItems = detected.filteredItems,
                        mergedOverlapCount = detected.mergedOverlapCount,
                        processedImageCount = uris.size,
                        failedImageCount = failedCount
                    ) to null
                }

                _billRecognitionState.value = BillRecognitionUiState(
                    isProcessing = false,
                    progressCurrent = uris.size,
                    progressTotal = uris.size,
                    result = batchResult,
                    errorMessage = errorMsg
                )
            } catch (t: Throwable) {
                _billRecognitionState.value = BillRecognitionUiState(
                    isProcessing = false,
                    progressCurrent = 0,
                    progressTotal = uris.size,
                    result = null,
                    errorMessage = t.localizedMessage ?: t.javaClass.simpleName
                )
            }
        }
    }

    suspend fun importRecognizedBills(
        items: List<RecognizedBillItem>,
        mode: CategoryAssignMode
    ): Int {
        val toImport = items.filter { it.selected && it.amountInCents > 0L }
        if (toImport.isEmpty()) return 0

        val entities = toImport.map { item ->
            val category = when (mode) {
                CategoryAssignMode.UNIFIED_BILL_SCAN -> Categories.CATEGORY_BILL_RECOGNITION
                CategoryAssignMode.MANUAL -> item.manualCategory.trim()
                    .ifBlank { Categories.CATEGORY_BILL_RECOGNITION }
            }
            val note = when (mode) {
                CategoryAssignMode.UNIFIED_BILL_SCAN ->
                    item.note.ifBlank { item.rawDescription }.trim()
                CategoryAssignMode.MANUAL -> item.note.trim()
            }
            TransactionEntity(
                id = 0L,
                type = item.type,
                amountInCents = item.amountInCents,
                category = category,
                note = note,
                timestamp = item.timestamp
            )
        }

        withContext(Dispatchers.IO) {
            dao.insertAll(entities)
        }
        LedgerWidgetProvider.refreshAll(appContext)

        entities.filter { it.isExpense }
            .maxByOrNull { it.timestamp }
            ?.let { latestExpense ->
                checkBudgetAlertsAfterExpense(latestExpense.category, latestExpense.timestamp)
            }

        return entities.size
    }

    fun clearBillRecognition() {
        _billRecognitionState.value = BillRecognitionUiState()
    }

    fun updateBillFilterConfig(config: BillFilterConfig) {
        billFilterPrefs.saveConfig(config)
        val saved = billFilterPrefs.getConfig()
        _billFilterConfig.value = saved
        reapplyFilterConfigToActiveSession(saved)
    }

    fun resetBillFilterConfig() {
        val defaults = billFilterPrefs.resetDefaults()
        _billFilterConfig.value = defaults
        reapplyFilterConfigToActiveSession(defaults)
    }

    private fun reapplyFilterConfigToActiveSession(config: BillFilterConfig) {
        val currentResult = _billRecognitionState.value.result ?: return
        val combined = currentResult.activeItems + currentResult.filteredItems
        val newActive = mutableListOf<RecognizedBillItem>()
        val newFiltered = mutableListOf<RecognizedBillItem>()
        combined.forEach { item ->
            val reason = BillTransferFilter.classifyFilterReason(
                description = item.rawDescription,
                extraContext = item.extraSubtext,
                config = config
            )
            if (reason == null) {
                newActive.add(
                    item.copy(
                        filterReason = null,
                        selected = if (item.filterReason != null) !item.isDuplicate else item.selected
                    )
                )
            } else {
                newFiltered.add(
                    item.copy(
                        filterReason = reason,
                        selected = false
                    )
                )
            }
        }
        _billRecognitionState.value = _billRecognitionState.value.copy(
            result = currentResult.copy(
                activeItems = newActive.sortedByDescending { it.timestamp },
                filteredItems = newFiltered.sortedByDescending { it.timestamp }
            )
        )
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
                themePrefs = themePrefs,
                localizationPrefs = localizationPrefs,
                recurringPrefs = recurringPrefs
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
                    localizationPrefs = localizationPrefs,
                    recurringPrefs = recurringPrefs,
                    replaceExisting = replaceExisting
                )
                refreshCategoryState()
                _themeMode.value = themePrefs.getThemeMode()
                _appLanguage.value = localizationPrefs.getLanguage()
                _appCurrency.value = localizationPrefs.getCurrency()
                Formatters.apply(_appLanguage.value.resolve(), _appCurrency.value)
                _recurringBills.value = recurringPrefs.getAll()
                val updatedCycle = budgetPrefs.getBillingCycleConfig()
                _billingCycleConfig.value = updatedCycle
                _selectedMonth.value = BillingPeriod.containing(
                    LocalDate.now(),
                    updatedCycle.effectiveStartDay
                ).anchorMonth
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
        val txDate = Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()).toLocalDate()
        val startDay = _billingCycleConfig.value.effectiveStartDay
        val period = BillingPeriod.containing(txDate, startDay)
        val (start, end) = period.rangeMillis()
        val threshold = budgetPrefs.getWarningThreshold()

        var triggeredMonth: BudgetSummary? = null
        val config = budgetPrefs.getBudgetConfig(period.anchorMonth)
        if (config.budgetInCents > 0L) {
            val totalExpense = dao.getTotalAmountBetween(TransactionEntity.TYPE_EXPENSE, start, end)
            val summary = BudgetSummary(
                period = period,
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

    private fun LocalDate.weekRangeMillis(): Pair<Long, Long> {
        val zone = ZoneId.systemDefault()
        val start = atStartOfDay(zone).toInstant().toEpochMilli()
        val end = plusDays(7).atStartOfDay(zone).toInstant().toEpochMilli()
        return start to end
    }
}
