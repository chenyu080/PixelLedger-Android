package com.pocketledger.app.ui

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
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

    var selectedTab by remember { mutableIntStateOf(0) }
    var showEditor by remember { mutableStateOf(false) }
    var editingTransaction by remember { mutableStateOf<TransactionEntity?>(null) }

    var showBudgetDialog by remember { mutableStateOf(false) }
    var showCategoryBudgetDialog by remember { mutableStateOf(false) }
    var editingCategoryBudget by remember { mutableStateOf<CategoryBudgetStatus?>(null) }

    var pendingExportReport by remember { mutableStateOf<BillExportReport?>(null) }
    var showExportDialog by remember { mutableStateOf(false) }
    var restoreReplaceMode by remember { mutableStateOf(false) }

    // 响应桌面小组件「+ 记一笔」快捷入口
    LaunchedEffect(quickAddSignal) {
        if (quickAddSignal > 0) {
            editingTransaction = null
            showEditor = true
        }
    }

    val selectedDate by viewModel.selectedDate.collectAsStateWithLifecycle()
    val selectedMonth by viewModel.selectedMonth.collectAsStateWithLifecycle()
    val allTransactions by viewModel.allTransactions.collectAsStateWithLifecycle()
    val dailyTransactions by viewModel.dailyTransactions.collectAsStateWithLifecycle()
    val monthlyTransactions by viewModel.monthlyTransactions.collectAsStateWithLifecycle()
    val monthlyExpenseByCategory by viewModel.monthlyExpenseByCategory.collectAsStateWithLifecycle()
    val monthlyIncomeByCategory by viewModel.monthlyIncomeByCategory.collectAsStateWithLifecycle()
    val monthlyBudgetSummary by viewModel.monthlyBudgetSummary.collectAsStateWithLifecycle()
    val monthlyCategoryBudgetStatuses by viewModel.monthlyCategoryBudgetStatuses.collectAsStateWithLifecycle()
    val dailyMonthBudgetSummary by viewModel.dailyMonthBudgetSummary.collectAsStateWithLifecycle()
    val expenseCategories by viewModel.expenseCategories.collectAsStateWithLifecycle()
    val incomeCategories by viewModel.incomeCategories.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val pendingBudgetAlert by viewModel.pendingBudgetAlert.collectAsStateWithLifecycle()

    // PDF 导出选择器
    val createPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val report = pendingExportReport
        if (uri != null && report != null) {
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    runCatching { PdfBillExporter.exportToUri(context, uri, report) }
                }
                if (result.isSuccess) {
                    snackbarHostState.showSnackbar("PDF 账单已保存：${report.suggestedFileName}")
                } else {
                    snackbarHostState.showSnackbar("导出失败：${result.exceptionOrNull()?.localizedMessage ?: "未知错误"}")
                }
            }
        }
    }

    // JSON 备份导出
    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val result = viewModel.exportJsonBackup(uri)
                if (result.isSuccess) {
                    snackbarHostState.showSnackbar("备份成功，共导出 ${result.getOrDefault(0)} 笔账单与全部设置")
                } else {
                    snackbarHostState.showSnackbar("备份失败：${result.exceptionOrNull()?.localizedMessage ?: "未知错误"}")
                }
            }
        }
    }

    // JSON 备份恢复
    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val result = viewModel.importJsonBackup(uri, replaceExisting = restoreReplaceMode)
                result.onSuccess { r ->
                    val modeLabel = if (restoreReplaceMode) "覆盖恢复完成" else "合并导入完成"
                    val skipText = if (r.skippedDuplicates > 0) "，跳过重复 ${r.skippedDuplicates} 笔" else ""
                    snackbarHostState.showSnackbar("$modeLabel：导入 ${r.importedTransactions} 笔$skipText")
                }.onFailure { err ->
                    snackbarHostState.showSnackbar("恢复失败：${err.localizedMessage ?: "文件格式不正确"}")
                }
            }
        }
    }

    // CSV 导出
    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val result = viewModel.exportCsv(uri)
                if (result.isSuccess) {
                    snackbarHostState.showSnackbar("CSV 导出成功，共 ${result.getOrDefault(0)} 笔账单")
                } else {
                    snackbarHostState.showSnackbar("导出失败：${result.exceptionOrNull()?.localizedMessage ?: "未知错误"}")
                }
            }
        }
    }

    fun buildCurrentReport(): BillExportReport {
        return if (selectedTab == 0) {
            BillExportReport.forDaily(
                date = selectedDate,
                transactions = dailyTransactions,
                budgetSummary = dailyMonthBudgetSummary
            )
        } else {
            BillExportReport.forMonthly(
                month = selectedMonth,
                transactions = monthlyTransactions,
                expenseByCategory = monthlyExpenseByCategory,
                incomeByCategory = monthlyIncomeByCategory,
                budgetSummary = monthlyBudgetSummary,
                categoryBudgetStatuses = monthlyCategoryBudgetStatuses
            )
        }
    }

    val topTitle = when (selectedTab) {
        0 -> "日账单"
        1 -> "月账单"
        2 -> "账单搜索"
        else -> "设置与备份"
    }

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
                    if (selectedTab == 0 || selectedTab == 1) {
                        IconButton(
                            onClick = {
                                pendingExportReport = buildCurrentReport()
                                showExportDialog = true
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PictureAsPdf,
                                contentDescription = "导出 PDF 账单",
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
            if (selectedTab != 3) {
                ExtendedFloatingActionButton(
                    onClick = {
                        editingTransaction = null
                        showEditor = true
                    },
                    containerColor = colors.summaryCardBg,
                    contentColor = Color.White,
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text("记一笔", fontWeight = FontWeight.SemiBold) }
                )
            }
        },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Filled.Today, contentDescription = "日账单") },
                    label = { Text("日账单") }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Filled.BarChart, contentDescription = "月账单") },
                    label = { Text("月账单") }
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Filled.Search, contentDescription = "搜索") },
                    label = { Text("搜索") }
                )
                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    icon = { Icon(Icons.Filled.Settings, contentDescription = "设置") },
                    label = { Text("设置") }
                )
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            when (selectedTab) {
                0 -> DailyScreen(
                    selectedDate = selectedDate,
                    transactions = dailyTransactions,
                    monthBudgetSummary = dailyMonthBudgetSummary,
                    onPreviousDay = { viewModel.shiftDate(-1) },
                    onNextDay = { viewModel.shiftDate(1) },
                    onSelectDate = { viewModel.selectDate(it) },
                    onBackToToday = { viewModel.selectToday() },
                    onBudgetBannerClick = { selectedTab = 1 },
                    onTransactionClick = { tx ->
                        editingTransaction = tx
                        showEditor = true
                    }
                )

                1 -> MonthlyScreen(
                    selectedMonth = selectedMonth,
                    transactions = monthlyTransactions,
                    expenseByCategory = monthlyExpenseByCategory,
                    incomeByCategory = monthlyIncomeByCategory,
                    budgetSummary = monthlyBudgetSummary,
                    categoryBudgetStatuses = monthlyCategoryBudgetStatuses,
                    onPreviousMonth = { viewModel.shiftMonth(-1) },
                    onNextMonth = { viewModel.shiftMonth(1) },
                    onBackToCurrentMonth = { viewModel.selectCurrentMonth() },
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

                2 -> SearchScreen(
                    allTransactions = allTransactions,
                    expenseCategories = expenseCategories,
                    incomeCategories = incomeCategories,
                    onTransactionClick = { tx ->
                        editingTransaction = tx
                        showEditor = true
                    }
                )

                else -> SettingsScreen(
                    themeMode = themeMode,
                    expenseCategories = expenseCategories,
                    incomeCategories = incomeCategories,
                    totalTransactionCount = allTransactions.size,
                    onThemeModeChange = { viewModel.setThemeMode(it) },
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
                scope.launch { snackbarHostState.showSnackbar("月度总预算已更新") }
            },
            onClear = { clearDefault ->
                viewModel.clearMonthlyBudget(selectedMonth, clearDefault)
                showBudgetDialog = false
                scope.launch { snackbarHostState.showSnackbar("已关闭月度总预算") }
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
                scope.launch { snackbarHostState.showSnackbar("已更新「$category」月度限额") }
            },
            onRemove = { category ->
                viewModel.removeCategoryBudget(category)
                showCategoryBudgetDialog = false
                editingCategoryBudget = null
                scope.launch { snackbarHostState.showSnackbar("已删除「$category」月度限额") }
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
                        text = "导出 PDF 账单",
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "账期：${report.periodLabel}（共 ${report.transactions.size} 笔记录）",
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
                            Text("保存到手机本地")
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
                                    uriResult.onSuccess { fileUri ->
                                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "application/pdf"
                                            putExtra(Intent.EXTRA_STREAM, fileUri)
                                            putExtra(Intent.EXTRA_SUBJECT, report.title)
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        context.startActivity(
                                            Intent.createChooser(shareIntent, "分享 PDF 账单")
                                        )
                                    }.onFailure { err ->
                                        snackbarHostState.showSnackbar(
                                            "分享失败：${err.localizedMessage ?: "未知错误"}"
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
                            Text("直接分享 / 发送到微信等")
                        }
                    }
                },
                confirmButton = {},
                dismissButton = {
                    TextButton(onClick = { showExportDialog = false }) {
                        Text("取消")
                    }
                }
            )
        }
    }
}
