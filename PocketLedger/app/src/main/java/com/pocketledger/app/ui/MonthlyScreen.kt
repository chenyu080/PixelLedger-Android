package com.pocketledger.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import com.pocketledger.app.data.BudgetSummary
import com.pocketledger.app.data.CategoryBudgetStatus
import com.pocketledger.app.data.CategoryTotal
import com.pocketledger.app.data.TransactionEntity
import com.pocketledger.app.ui.theme.LocalLedgerColors
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import java.util.Locale

@Composable
fun MonthlyScreen(
    selectedMonth: YearMonth,
    transactions: List<TransactionEntity>,
    expenseByCategory: List<CategoryTotal>,
    incomeByCategory: List<CategoryTotal>,
    budgetSummary: BudgetSummary,
    categoryBudgetStatuses: List<CategoryBudgetStatus>,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onBackToCurrentMonth: () -> Unit,
    onEditBudgetClick: () -> Unit,
    onAddCategoryBudgetClick: () -> Unit,
    onEditCategoryBudgetClick: (CategoryBudgetStatus) -> Unit,
    onTransactionClick: (TransactionEntity) -> Unit
) {
    val colors = LocalLedgerColors.current
    var showExpenseStats by remember { mutableStateOf(true) }

    val totalExpense = remember(transactions) {
        transactions.filter { it.isExpense }.sumOf { it.amountInCents }
    }
    val totalIncome = remember(transactions) {
        transactions.filter { !it.isExpense }.sumOf { it.amountInCents }
    }
    val netBalance = totalIncome - totalExpense
    val isCurrentMonth = selectedMonth == YearMonth.now()

    val groupedByDay = remember(transactions) {
        val zone = ZoneId.systemDefault()
        transactions
            .groupBy { Instant.ofEpochMilli(it.timestamp).atZone(zone).toLocalDate() }
            .toSortedMap(compareByDescending { it })
    }

    val activeCategories = if (showExpenseStats) expenseByCategory else incomeByCategory
    val activeTotal = if (showExpenseStats) totalExpense else totalIncome
    val activeType = if (showExpenseStats) TransactionEntity.TYPE_EXPENSE else TransactionEntity.TYPE_INCOME
    val activeColor = if (showExpenseStats) colors.expense else colors.income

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
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = onPreviousMonth) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "上个月"
                        )
                    }

                    Text(
                        text = Formatters.formatMonth(selectedMonth) + if (isCurrentMonth) " · 本月" else "",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )

                    IconButton(onClick = onNextMonth) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "下个月"
                        )
                    }
                }

                if (!isCurrentMonth) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        TextButton(onClick = onBackToCurrentMonth) {
                            Text("回到本月")
                        }
                    }
                }
            }
        }

        item {
            SummaryCard(
                title = "月度收支概览",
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

        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "分类原因占比",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = showExpenseStats,
                                onClick = { showExpenseStats = true },
                                label = { Text("支出") }
                            )
                            FilterChip(
                                selected = !showExpenseStats,
                                onClick = { showExpenseStats = false },
                                label = { Text("收入") }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    if (activeCategories.isEmpty() || activeTotal == 0L) {
                        Text(
                            text = if (showExpenseStats) "本月暂无支出数据" else "本月暂无收入数据",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    } else {
                        activeCategories.forEachIndexed { index, item ->
                            val ratio = (item.totalCents.toFloat() / activeTotal.toFloat()).coerceIn(0f, 1f)
                            val percentText = String.format(Locale.US, "%.1f%%", ratio * 100f)

                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Categories.iconFor(item.category, activeType),
                                        contentDescription = null,
                                        tint = activeColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = item.category,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = percentText,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.textSecondary
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = Formatters.formatCents(item.totalCents),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = activeColor
                                    )
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                LinearProgressIndicator(
                                    progress = { ratio },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(7.dp)
                                        .clip(RoundedCornerShape(50)),
                                    color = activeColor,
                                    trackColor = activeColor.copy(alpha = 0.14f)
                                )
                            }

                            if (index < activeCategories.lastIndex) {
                                Spacer(modifier = Modifier.height(12.dp))
                            }
                        }
                    }
                }
            }
        }

        if (transactions.isEmpty()) {
            item {
                EmptyBillCard(
                    message = "这个月还没有账单记录",
                    subMessage = "点击右下角「记一笔」开始记录吧"
                )
            }
        } else {
            item {
                Text(
                    text = "按日账单明细",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(start = 4.dp, top = 4.dp)
                )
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
