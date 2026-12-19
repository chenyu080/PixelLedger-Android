package com.pocketledger.app.ui

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pocketledger.app.data.CategoryBudgetStatus
import com.pocketledger.app.data.TransactionEntity
import com.pocketledger.app.export.BackupManager
import com.pocketledger.app.export.BillExportReport
import com.pocketledger.app.export.PdfBillExporter
import com.pocketledger.app.ui.theme.LocalLedgerColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LedgerApp(
    viewModel: LedgerViewModel,
    quickAddSignal: Int = 0
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val colors = LocalLedgerColors.current
    val s = LocalAppStrings.current

    // 0 = 日账单, 1 = 周账单, 2 = 月/账期, 3 = 搜索, 4 = 设置
    var selectedTab by remember { mutableIntStateOf(0) }
    var showEditor by remember { mutableStateOf(false) }
    var editingTransaction by remember { mutableStateOf<TransactionEntity?>(null) }

    var showBillingCycleDialog by remember { mutableStateOf(false) }
    var showRecurringDialog by remember { mutableStateOf(false) }
    var showDueConfirmDialog by remember { mutableStateOf(false) }
    var hasAutoShownDueDialog by remember { mutableStateOf(false) }

    var showBudgetDialog by remember { mutableStateOf(false) }
    var showCategoryBudgetDialog by remember { mutableStateOf(false) }
    var editingCategoryBudget by remember { mutableStateOf<CategoryBudgetStatus?>(null) }

    var pendingExportReport by remember { mutableStateOf<BillExportReport?>(null) }
    var showExportDialog by remember { mutableStateOf(false) }
    var restoreReplaceMode by remember { mutableStateOf(false) }
    var showBillImportDialog by remember { mutableStateOf(false) }
    var showBillFilterDialog by remember { mutableStateOf(false) }

    LaunchedEffect(quickAddSignal) {
        if (quickAddSignal > 0) {
            editingTransaction = null
            showEditor = true
        }
    }

    val selectedDate by viewModel.selectedDate.collectAsStateWithLifecycle()
    val selectedWeekStart by viewModel.selectedWeekStart.collectAsStateWithLifecycle()
    val selectedMonth by viewModel.selectedMonth.collectAsStateWithLifecycle()
    val selectedPeriod by viewModel.selectedPeriod.collectAsStateWithLifecycle()
    val billingCycleConfig by viewModel.billingCycleConfig.collectAsStateWithLifecycle()
    val recurringBills by viewModel.recurringBills.collectAsStateWithLifecycle()
    val pendingRecurring by viewModel.pendingRecurringConfirmations.collectAsStateWithLifecycle()
    val autoPostNotice by viewModel.autoPostNotice.collectAsStateWithLifecycle()

    val allTransactions by viewModel.allTransactions.collectAsStateWithLifecycle()
    val dailyTransactions by viewModel.dailyTransactions.collectAsStateWithLifecycle()
    val dailyExpenseByCategory by viewModel.dailyExpenseByCategory.collectAsStateWithLifecycle()
    val dailyIncomeByCategory by viewModel.dailyIncomeByCategory.collectAsStateWithLifecycle()

    val weeklyTransactions by viewModel.weeklyTransactions.collectAsStateWithLifecycle()
    val weeklyExpenseByCategory by viewModel.weeklyExpenseByCategory.collectAsStateWithLifecycle()
    val weeklyIncomeByCategory by viewModel.weeklyIncomeByCategory.collectAsStateWithLifecycle()

    val monthlyTransactions by viewModel.monthlyTransactions.collectAsStateWithLifecycle()
    val monthlyExpenseByCategory by viewModel.monthlyExpenseByCategory.collectAsStateWithLifecycle()
    val monthlyIncomeByCategory by viewModel.monthlyIncomeByCategory.collectAsStateWithLifecycle()

    val monthlyBudgetSummary by viewModel.monthlyBudgetSummary.collectAsStateWithLifecycle()
    val monthlyCategoryBudgetStatuses by viewModel.monthlyCategoryBudgetStatuses.collectAsStateWithLifecycle()
    val dailyMonthBudgetSummary by viewModel.dailyMonthBudgetSummary.collectAsStateWithLifecycle()
    val expenseCategories by viewModel.expenseCategories.collectAsStateWithLifecycle()
    val incomeCategories by viewModel.incomeCategories.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val appLanguage by viewModel.appLanguage.collectAsStateWithLifecycle()
    val appCurrency by viewModel.appCurrency.collectAsStateWithLifecycle()
    val pendingBudgetAlert by viewModel.pendingBudgetAlert.collectAsStateWithLifecycle()
    val billRecognitionState by viewModel.billRecognitionState.collectAsStateWithLifecycle()
    val billFilterConfig by viewModel.billFilterConfig.collectAsStateWithLifecycle()

    LaunchedEffect(autoPostNotice) {
        val count = autoPostNotice
        if (count != null && count > 0) {
            snackbarHostState.showSnackbar(s.recurringAutoPostedNotice(count))
            viewModel.consumeAutoPostNotice()
        }
    }

    LaunchedEffect(pendingRecurring.size) {
        if (pendingRecurring.isNotEmpty() && !hasAutoShownDueDialog) {
            hasAutoShownDueDialog = true
            showDueConfirmDialog = true
        }
    }

    val createPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val report = pendingExportReport
        if (uri != null && report != null) {
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    runCatching { PdfBillExporter.exportToUri(context, uri, report) }
                }
                val latestS = AppStrings(Formatters.currentLanguage)
                if (result.isSuccess) {
                    snackbarHostState.showSnackbar(latestS.pdfSaved(report.suggestedFileName))
                } else {
                    snackbarHostState.showSnackbar(latestS.exportFailed(result.exceptionOrNull()?.localizedMessage))
                }
            }
        }
    }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val result = viewModel.exportJsonBackup(uri)
                val latestS = AppStrings(Formatters.currentLanguage)
                if (result.isSuccess) {
                    snackbarHostState.showSnackbar(latestS.jsonBackupSuccess(result.getOrDefault(0)))
                } else {
                    snackbarHostState.showSnackbar(latestS.jsonBackupFailed(result.exceptionOrNull()?.localizedMessage))
                }
            }
        }
    }

    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val result = viewModel.importJsonBackup(uri, replaceExisting = restoreReplaceMode)
                val latestS = AppStrings(Formatters.currentLanguage)
                result.onSuccess { r ->
                    snackbarHostState.showSnackbar(
                        latestS.restoreSuccess(
                            replace = restoreReplaceMode,
                            imported = r.importedTransactions,
                            skipped = r.skippedDuplicates
                        )
                    )
                }.onFailure { err ->
                    snackbarHostState.showSnackbar(latestS.restoreFailed(err.localizedMessage))
                }
            }
        }
    }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val result = viewModel.exportCsv(uri)
                val latestS = AppStrings(Formatters.currentLanguage)
                if (result.isSuccess) {
                    snackbarHostState.showSnackbar(latestS.csvExportSuccess(result.getOrDefault(0)))
                } else {
                    snackbarHostState.showSnackbar(latestS.exportFailed(result.exceptionOrNull()?.localizedMessage))
                }
            }
        }
    }

    val billImagesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 20)
    ) { uris ->
        if (uris.isNotEmpty()) {
            showBillImportDialog = true
            viewModel.recognizeBillImages(uris)
        }
    }

    fun buildCurrentReport(): BillExportReport {
        return when (selectedTab) {
            0 -> BillExportReport.forDaily(
                date = selectedDate,
                transactions = dailyTransactions,
                expenseByCategory = dailyExpenseByCategory,
                incomeByCategory = dailyIncomeByCategory,
                budgetSummary = dailyMonthBudgetSummary
            )

            1 -> BillExportReport.forWeekly(
                weekStart = selectedWeekStart,
                transactions = weeklyTransactions,
                expenseByCategory = weeklyExpenseByCategory,
                incomeByCategory = weeklyIncomeByCategory
            )

            else -> BillExportReport.forMonthly(
                period = selectedPeriod,
                transactions = monthlyTransactions,
                expenseByCategory = monthlyExpenseByCategory,
                incomeByCategory = monthlyIncomeByCategory,
                budgetSummary = monthlyBudgetSummary,
                categoryBudgetStatuses = monthlyCategoryBudgetStatuses
            )
        }
    }

    val topTitle = when (selectedTab) {
        0 -> s.topTitleDaily
        1 -> s.topTitleWeekly
        2 -> if (billingCycleConfig.isCustomCycle) s.topTitleCycle else s.topTitleMonthly
        3 -> s.topTitleSearch
        else -> s.topTitleSettings
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = topTitle,
                        fontWeight = FontWeight.Bold
                    )
                },
                actions = {
                    if (selectedTab in 0..2) {
                        IconButton(
                            onClick = {
                                showBillImportDialog = true
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DocumentScanner,
                                contentDescription = s.billScanDesc,
                                tint = colors.brandAccent
                            )
                        }
                        IconButton(
                            onClick = {
                                pendingExportReport = buildCurrentReport()
                                showExportDialog = true
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PictureAsPdf,
                                contentDescription = s.exportPdfDesc,
                                tint = colors.brandAccent
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        floatingActionButton = {
            if (selectedTab != 4) {
                ExtendedFloatingActionButton(
                    onClick = {
                        editingTransaction = null
                        showEditor = true
                    },
                    containerColor = colors.summaryCardBg,
                    contentColor = Color.White,
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text(s.quickAddFab, fontWeight = FontWeight.SemiBold) }
                )
            }
        },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Filled.Today, contentDescription = s.tabDaily) },
                    label = { Text(s.tabDaily, maxLines = 1, softWrap = false) }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Filled.DateRange, contentDescription = s.tabWeekly) },
                    label = { Text(s.tabWeekly, maxLines = 1, softWrap = false) }
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Filled.BarChart, contentDescription = s.tabMonthly) },
                    label = {
                        Text(
                            text = if (billingCycleConfig.isCustomCycle) s.tabCycle else s.tabMonthly,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                )
                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    icon = { Icon(Icons.Filled.Search, contentDescription = s.tabSearch) },
                    label = { Text(s.tabSearch, maxLines = 1, softWrap = false) }
                )
                NavigationBarItem(
                    selected = selectedTab == 4,
                    onClick = { selectedTab = 4 },
                    icon = { Icon(Icons.Filled.Settings, contentDescription = s.tabSettings) },
                    label = { Text(s.tabSettings, maxLines = 1, softWrap = false) }
                )
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            when (selectedTab) {
                0 -> DailyScreen(
                    selectedDate = selectedDate,
                    transactions = dailyTransactions,
                    expenseByCategory = dailyExpenseByCategory,
                    incomeByCategory = dailyIncomeByCategory,
                    monthBudgetSummary = dailyMonthBudgetSummary,
                    pendingRecurringCount = pendingRecurring.size,
                    onPreviousDay = { viewModel.shiftDate(-1) },
                    onNextDay = { viewModel.shiftDate(1) },
                    onSelectDate = { viewModel.selectDate(it) },
                    onBackToToday = { viewModel.selectToday() },
                    onBudgetBannerClick = { selectedTab = 2 },
                    onPendingRecurringClick = { showDueConfirmDialog = true },
                    onTransactionClick = { tx ->
                        editingTransaction = tx
                        showEditor = true
                    }
                )

                1 -> WeeklyScreen(
                    weekStart = selectedWeekStart,
                    transactions = weeklyTransactions,
                    expenseByCategory = weeklyExpenseByCategory,
                    incomeByCategory = weeklyIncomeByCategory,
                    onPreviousWeek = { viewModel.shiftWeek(-1) },
                    onNextWeek = { viewModel.shiftWeek(1) },
                    onBackToCurrentWeek = { viewModel.selectCurrentWeek() },
                    onTransactionClick = { tx ->
                        editingTransaction = tx
                        showEditor = true
                    }
                )

                2 -> MonthlyScreen(
                    selectedPeriod = selectedPeriod,
                    billingCycleConfig = billingCycleConfig,
                    transactions = monthlyTransactions,
                    expenseByCategory = monthlyExpenseByCategory,
                    incomeByCategory = monthlyIncomeByCategory,
                    budgetSummary = monthlyBudgetSummary,
                    categoryBudgetStatuses = monthlyCategoryBudgetStatuses,
                    onPreviousMonth = { viewModel.shiftMonth(-1) },
                    onNextMonth = { viewModel.shiftMonth(1) },
                    onBackToCurrentMonth = { viewModel.selectCurrentMonth() },
                    onBillingCycleClick = { showBillingCycleDialog = true },
                    onEditBudgetClick = { showBudgetDialog = true },
                    onAddCategoryBudgetClick = {
                        editingCategoryBudget = null
                        showCategoryBudgetDialog = true
                    },
                    onEditCategoryBudgetClick = { st ->
                        editingCategoryBudget = st
                        showCategoryBudgetDialog = true
                    },
                    onTransactionClick = { tx ->
                        editingTransaction = tx
                        showEditor = true
                    }
                )

                3 -> SearchScreen(
                    allTransactions = allTransactions,
                    billingCycleConfig = billingCycleConfig,
                    expenseCategories = expenseCategories,
                    incomeCategories = incomeCategories,
                    onTransactionClick = { tx ->
                        editingTransaction = tx
                        showEditor = true
                    }
                )

                else -> SettingsScreen(
                    themeMode = themeMode,
                    appLanguage = appLanguage,
                    appCurrency = appCurrency,
                    billingCycleConfig = billingCycleConfig,
                    recurringBills = recurringBills,
                    expenseCategories = expenseCategories,
                    incomeCategories = incomeCategories,
                    totalTransactionCount = allTransactions.size,
                    onThemeModeChange = { viewModel.setThemeMode(it) },
                    onSelectLanguage = { viewModel.setAppLanguage(it) },
                    onSelectCurrency = { viewModel.setAppCurrency(it) },
                    onBillRecognitionClick = { showBillImportDialog = true },
                    onBillFilterSettingsClick = { showBillFilterDialog = true },
                    onBillingCycleClick = { showBillingCycleDialog = true },
                    onRecurringBillsClick = { showRecurringDialog = true },
                    onAddCategory = { type, name -> viewModel.addCategory(type, name) },
                    onRemoveCategory = { type, name -> viewModel.removeCategory(type, name) },
                    onResetCategories = { type -> viewModel.resetCategories(type) },
                    onExportJsonBackup = {
                        exportJsonLauncher.launch(BackupManager.suggestedJsonFileName())
                    },
                    onImportJsonBackupMerge = {
                        restoreReplaceMode = false
                        importJsonLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                    },
                    onImportJsonBackupReplace = {
                        restoreReplaceMode = true
                        importJsonLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                    },
                    onExportCsv = {
                        exportCsvLauncher.launch(BackupManager.suggestedCsvFileName())
                    },
                    onShowMessage = { msg ->
                        scope.launch { snackbarHostState.showSnackbar(msg) }
                    }
                )
            }
        }
    }

    if (showRecurringDialog) {
        RecurringBillsDialog(
            bills = recurringBills,
            expenseCategories = expenseCategories,
            incomeCategories = incomeCategories,
            onDismiss = { showRecurringDialog = false },
            onUpsert = { bill ->
                viewModel.upsertRecurringBill(bill)
                scope.launch { snackbarHostState.showSnackbar(s.recurringSaved(bill.title)) }
            },
            onDelete = { id ->
                viewModel.deleteRecurringBill(id)
                scope.launch { snackbarHostState.showSnackbar(s.recurringDeleted) }
            },
            onPostNow = { bill ->
                viewModel.postRecurringBillNow(bill)
                scope.launch { snackbarHostState.showSnackbar(s.recurringPostedNow(bill.title)) }
            }
        )
    }

    if (showDueConfirmDialog && pendingRecurring.isNotEmpty()) {
        DueRecurringConfirmDialog(
            dueList = pendingRecurring,
            onConfirmOne = { occ ->
                viewModel.confirmRecurringOccurrence(occ)
                scope.launch { snackbarHostState.showSnackbar(s.recurringConfirmedOne(occ.bill.title)) }
            },
            onSkipOne = { occ ->
                viewModel.skipRecurringOccurrence(occ)
                scope.launch { snackbarHostState.showSnackbar(s.recurringSkippedOne(occ.bill.title)) }
            },
            onConfirmAll = {
                val count = pendingRecurring.size
                viewModel.confirmAllPendingRecurring()
                showDueConfirmDialog = false
                scope.launch { snackbarHostState.showSnackbar(s.recurringConfirmedAll(count)) }
            },
            onDismiss = { showDueConfirmDialog = false }
        )
    }

    if (showBillingCycleDialog) {
        BillingCycleDialog(
            currentConfig = billingCycleConfig,
            onDismiss = { showBillingCycleDialog = false },
            onSave = { isCustom, startDay ->
                viewModel.saveBillingCycle(isCustom, startDay)
                showBillingCycleDialog = false
                scope.launch {
                    val tip = if (isCustom) {
                        s.switchedCustomCycle(startDay)
                    } else {
                        s.switchedNaturalMonth
                    }
                    snackbarHostState.showSnackbar(tip)
                }
            }
        )
    }

    if (showEditor) {
        TransactionEditorSheet(
            editingTransaction = editingTransaction,
            defaultDate = selectedDate,
            expenseCategories = expenseCategories,
            incomeCategories = incomeCategories,
            onQuickAddCategory = { type, name -> viewModel.addCategory(type, name) },
            onDismiss = {
                showEditor = false
                editingTransaction = null
            },
            onSave = { id, type, cents, category, note, timestamp ->
                viewModel.saveTransaction(id, type, cents, category, note, timestamp)
                showEditor = false
                editingTransaction = null
            },
            onDelete = { tx ->
                viewModel.deleteTransaction(tx)
                showEditor = false
                editingTransaction = null
            }
        )
    }

    if (showBudgetDialog) {
        BudgetSettingDialog(
            summary = monthlyBudgetSummary,
            onDismiss = { showBudgetDialog = false },
            onSave = { budgetCents, threshold, applyDefault ->
                viewModel.saveMonthlyBudget(
                    month = selectedMonth,
                    budgetInCents = budgetCents,
                    warningThresholdPercent = threshold,
                    applyAsDefault = applyDefault
                )
                showBudgetDialog = false
                scope.launch { snackbarHostState.showSnackbar(s.budgetUpdated) }
            },
            onClear = { clearDefault ->
                viewModel.clearMonthlyBudget(selectedMonth, clearDefault)
                showBudgetDialog = false
                scope.launch { snackbarHostState.showSnackbar(s.budgetDisabled) }
            }
        )
    }

    if (showCategoryBudgetDialog) {
        CategoryBudgetDialog(
            expenseCategories = expenseCategories,
            editingStatus = editingCategoryBudget,
            onDismiss = {
                showCategoryBudgetDialog = false
                editingCategoryBudget = null
            },
            onSave = { category, cents ->
                viewModel.saveCategoryBudget(category, cents)
                showCategoryBudgetDialog = false
                editingCategoryBudget = null
                scope.launch { snackbarHostState.showSnackbar(s.catBudgetUpdated(category)) }
            },
            onRemove = { category ->
                viewModel.removeCategoryBudget(category)
                showCategoryBudgetDialog = false
                editingCategoryBudget = null
                scope.launch { snackbarHostState.showSnackbar(s.catBudgetRemoved(category)) }
            }
        )
    }

    pendingBudgetAlert?.let { alertPayload ->
        BudgetAlertDialog(
            payload = alertPayload,
            onDismiss = { viewModel.dismissBudgetAlert() }
        )
    }

    if (showExportDialog) {
        val report = pendingExportReport
        if (report != null) {
            AlertDialog(
                onDismissRequest = { showExportDialog = false },
                icon = {
                    Icon(
                        imageVector = Icons.Filled.PictureAsPdf,
                        contentDescription = null,
                        tint = colors.brandAccent,
                        modifier = Modifier.size(30.dp)
                    )
                },
                title = {
                    Text(
                        text = s.exportPdfDialogTitle,
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = s.exportPdfDialogSummary(report.periodLabel, report.transactions.size),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Button(
                            onClick = {
                                showExportDialog = false
                                createPdfLauncher.launch(report.suggestedFileName)
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Download,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(s.saveToPhone)
                        }
                        OutlinedButton(
                            onClick = {
                                showExportDialog = false
                                scope.launch {
                                    val uriResult = withContext(Dispatchers.IO) {
                                        runCatching {
                                            PdfBillExporter.exportToShareUri(context, report)
                                        }
                                    }
                                    val latestS = AppStrings(Formatters.currentLanguage)
                                    uriResult.onSuccess { fileUri ->
                                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "application/pdf"
                                            putExtra(Intent.EXTRA_STREAM, fileUri)
                                            putExtra(Intent.EXTRA_SUBJECT, report.title)
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        context.startActivity(
                                            Intent.createChooser(shareIntent, latestS.shareChooserTitle)
                                        )
                                    }.onFailure { err ->
                                        snackbarHostState.showSnackbar(
                                            latestS.shareFailed(err.localizedMessage)
                                        )
                                    }
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Share,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(s.sharePdf)
                        }
                    }
                },
                confirmButton = {},
                dismissButton = {
                    TextButton(onClick = { showExportDialog = false }) {
                        Text(s.cancel)
                    }
                }
            )
        }
    }

        if (showBillImportDialog) {
            BillImportDialog(
                uiState = billRecognitionState,
                expenseCategories = expenseCategories,
                incomeCategories = incomeCategories,
                onPickImages = {
                    billImagesLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onOpenFilterSettings = { showBillFilterDialog = true },
                onConfirmImport = { items, mode ->
                    scope.launch {
                        val imported = viewModel.importRecognizedBills(items, mode)
                        showBillImportDialog = false
                        viewModel.clearBillRecognition()
                        if (imported > 0) {
                            snackbarHostState.showSnackbar(s.billScanImportSuccess(imported))
                        }
                    }
                },
                onDismiss = {
                    showBillImportDialog = false
                    viewModel.clearBillRecognition()
                }
            )
        }

        if (showBillFilterDialog) {
            BillFilterSettingsDialog(
                config = billFilterConfig,
                onUpdateConfig = { viewModel.updateBillFilterConfig(it) },
                onResetDefaults = { viewModel.resetBillFilterConfig() },
                onDismiss = { showBillFilterDialog = false }
            )
        }
    }
}
