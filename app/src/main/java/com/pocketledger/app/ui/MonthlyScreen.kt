package com.pocketledger.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pocketledger.app.data.BillingCycleConfig
import com.pocketledger.app.data.BillingPeriod
import com.pocketledger.app.data.BudgetSummary
import com.pocketledger.app.data.CategoryBudgetStatus
import com.pocketledger.app.data.CategoryTotal
import com.pocketledger.app.data.TransactionEntity
import com.pocketledger.app.ui.theme.LocalLedgerColors
import java.time.Instant
import java.time.ZoneId

@Composable
fun MonthlyScreen(
    selectedPeriod: BillingPeriod,
    billingCycleConfig: BillingCycleConfig,
    transactions: List<TransactionEntity>,
    expenseByCategory: List<CategoryTotal>,
    incomeByCategory: List<CategoryTotal>,
    budgetSummary: BudgetSummary,
    categoryBudgetStatuses: List<CategoryBudgetStatus>,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onBackToCurrentMonth: () -> Unit,
    onBillingCycleClick: () -> Unit,
    onEditBudgetClick: () -> Unit,
    onAddCategoryBudgetClick: () -> Unit,
    onEditCategoryBudgetClick: (CategoryBudgetStatus) -> Unit,
    onTransactionClick: (TransactionEntity) -> Unit
) {
    val colors = LocalLedgerColors.current
    var filterCategory by remember(selectedPeriod) { mutableStateOf<String?>(null) }

    val totalExpense = remember(transactions) {
        transactions.filter { it.isExpense }.sumOf { it.amountInCents }
    }
    val totalIncome = remember(transactions) {
        transactions.filter { !it.isExpense }.sumOf { it.amountInCents }
    }
    val netBalance = totalIncome - totalExpense
    val isCurrentPeriod = selectedPeriod.isCurrent()

    val displayedTransactions = remember(transactions, filterCategory) {
        if (filterCategory == null) transactions else transactions.filter { it.category == filterCategory }
    }

    val groupedByDay = remember(displayedTransactions) {
        val zone = ZoneId.systemDefault()
        displayedTransactions
            .groupBy { Instant.ofEpochMilli(it.timestamp).atZone(zone).toLocalDate() }
            .toSortedMap(compareByDescending { it })
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(onClick = onPreviousMonth) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = "上一账期"
                            )
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            val currentTag = if (isCurrentPeriod) {
                                if (selectedPeriod.isCustomCycle) " · 本期" else " · 本月"
                            } else {
                                ""
                            }
                            Text(
                                text = Formatters.formatPeriodTitle(selectedPeriod) + currentTag,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${Formatters.formatPeriodRange(selectedPeriod)}（${selectedPeriod.totalDays}天）",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary
                            )
                        }

                        IconButton(onClick = onNextMonth) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "下一账期"
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = colors.brandAccent.copy(alpha = 0.12f),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable(onClick = onBillingCycleClick)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DateRange,
                                    contentDescription = null,
                                    tint = colors.brandAccent,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = if (billingCycleConfig.isCustomCycle) {
                                        "自定义账期：每月${billingCycleConfig.effectiveStartDay}日开始 · 切换"
                                    } else {
                                        "固定每月1日开始 · 切换"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.brandAccent
                                )
                            }
                        }

                        if (!isCurrentPeriod) {
                            Spacer(modifier = Modifier.width(8.dp))
                            TextButton(onClick = onBackToCurrentMonth) {
                                Text(if (selectedPeriod.isCustomCycle) "回到本期" else "回到本月")
                            }
                        }
                    }
                }
            }
        }

        item {
            SummaryCard(
                title = if (selectedPeriod.isCustomCycle) "本账期收支概览" else "月度收支概览",
                expenseCents = totalExpense,
                incomeCents = totalIncome,
                balanceCents = netBalance,
                count = transactions.size
            )
        }

        item {
            MonthlyBudgetCard(
                summary = budgetSummary,
                onEditClick = onEditBudgetClick
            )
        }

        item {
            CategoryBudgetsCard(
                statuses = categoryBudgetStatuses,
                onAddClick = onAddCategoryBudgetClick,
                onEditStatusClick = onEditCategoryBudgetClick
            )
        }

        // 账期消费趋势图（支持柱状图 / 折线图切换 + 点击查看每日详情）
        item {
            SpendingTrendChartCard(
                title = if (selectedPeriod.isCustomCycle) "账期消费趋势图" else "本月消费趋势图",
                startDate = selectedPeriod.startDate,
                endDateInclusive = selectedPeriod.endDateInclusive,
                transactions = transactions,
                elapsedDaysForAverage = if (budgetSummary.elapsedDays > 0) budgetSummary.elapsedDays else selectedPeriod.totalDays,
                dailyBudgetReferenceCents = budgetSummary.plannedDailyBudgetInCents,
                defaultLineMode = false
            )
        }

        // 本账期 / 本月各类消费总和统计
        item {
            CategoryTotalsCard(
                title = if (selectedPeriod.isCustomCycle) "本账期各类消费总和" else "本月各类消费总和",
                expenseByCategory = expenseByCategory,
                incomeByCategory = incomeByCategory,
                selectedFilterCategory = filterCategory,
                onToggleFilterCategory = { filterCategory = it }
            )
        }

        if (transactions.isEmpty()) {
            item {
                EmptyBillCard(
                    message = "这个账期还没有账单记录",
                    subMessage = "点击右下角「记一笔」开始记录吧"
                )
            }
        } else {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 4.dp, top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (filterCategory == null) {
                            "按日账单明细"
                        } else {
                            "已筛选「$filterCategory」（${displayedTransactions.size} 笔）"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textSecondary
                    )
                    if (filterCategory != null) {
                        TextButton(onClick = { filterCategory = null }) {
                            Text("显示全部")
                        }
                    }
                }
            }

            groupedByDay.forEach { (date, dayList) ->
                val dayExpense = dayList.filter { it.isExpense }.sumOf { it.amountInCents }
                val dayIncome = dayList.filter { !it.isExpense }.sumOf { it.amountInCents }

                item(key = "header_$date") {
                    Column(modifier = Modifier.padding(top = 6.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = Formatters.formatShortDateWithWeekday(date),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "支 ${Formatters.formatCents(dayExpense)}  收 ${Formatters.formatCents(dayIncome)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textSecondary
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                    }
                }

                items(dayList, key = { it.id }) { tx ->
                    TransactionRowCard(
                        transaction = tx,
                        showFullDate = false,
                        onClick = { onTransactionClick(tx) }
                    )
                }
            }
        }
    }
}
