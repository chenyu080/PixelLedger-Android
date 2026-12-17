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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pocketledger.app.data.CategoryTotal
import com.pocketledger.app.data.TransactionEntity
import com.pocketledger.app.ui.theme.LocalLedgerColors
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

@Composable
fun WeeklyScreen(
    weekStart: LocalDate,
    transactions: List<TransactionEntity>,
    expenseByCategory: List<CategoryTotal>,
    incomeByCategory: List<CategoryTotal>,
    onPreviousWeek: () -> Unit,
    onNextWeek: () -> Unit,
    onBackToCurrentWeek: () -> Unit,
    onTransactionClick: (TransactionEntity) -> Unit
) {
    val colors = LocalLedgerColors.current
    val s = LocalAppStrings.current
    val weekEnd = remember(weekStart) { weekStart.plusDays(6) }
    val today = LocalDate.now()
    val currentWeekStart = remember(today) {
        today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    }
    val isCurrentWeek = weekStart == currentWeekStart

    var filterCategory by remember(weekStart) { mutableStateOf<String?>(null) }

    val totalExpense = remember(transactions) {
        transactions.filter { it.isExpense }.sumOf { it.amountInCents }
    }
    val totalIncome = remember(transactions) {
        transactions.filter { !it.isExpense }.sumOf { it.amountInCents }
    }
    val netBalance = totalIncome - totalExpense

    val elapsedDays = remember(weekStart, weekEnd, today) {
        when {
            today.isAfter(weekEnd) -> 7
            today.isBefore(weekStart) -> 7
            else -> (ChronoUnit.DAYS.between(weekStart, today).toInt() + 1).coerceIn(1, 7)
        }
    }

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
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(onClick = onPreviousWeek) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = s.prevWeek
                            )
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = Formatters.formatWeekRange(weekStart) + if (isCurrentWeek) s.thisWeekSuffix else "",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = s.weekSubtitle(weekStart.year),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary
                            )
                        }

                        IconButton(onClick = onNextWeek) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = s.nextWeek
                            )
                        }
                    }

                    if (!isCurrentWeek) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            TextButton(onClick = onBackToCurrentWeek) {
                                Text(s.backToCurrentWeek)
                            }
                        }
                    }
                }
            }
        }

        item {
            SummaryCard(
                title = s.weeklyOverview,
                expenseCents = totalExpense,
                incomeCents = totalIncome,
                balanceCents = netBalance,
                count = transactions.size
            )
        }

        item {
            SpendingTrendChartCard(
                title = s.weeklyTrendTitle,
                startDate = weekStart,
                endDateInclusive = weekEnd,
                transactions = transactions,
                elapsedDaysForAverage = elapsedDays,
                dailyBudgetReferenceCents = null,
                defaultLineMode = false
            )
        }

        item {
            CategoryTotalsCard(
                title = s.weeklyCategoryTotals,
                expenseByCategory = expenseByCategory,
                incomeByCategory = incomeByCategory,
                selectedFilterCategory = filterCategory,
                onToggleFilterCategory = { filterCategory = it }
            )
        }

        if (transactions.isEmpty()) {
            item {
                EmptyBillCard(
                    message = s.emptyWeeklyTitle,
                    subMessage = s.emptyTapAddSub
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
                            s.weeklyDetailsTitle
                        } else {
                            s.filteredSummary(filterCategory!!, displayedTransactions.size)
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textSecondary
                    )
                    if (filterCategory != null) {
                        TextButton(onClick = { filterCategory = null }) {
                            Text(s.showAll)
                        }
                    }
                }
            }

            groupedByDay.forEach { (date, dayList) ->
                val dayExpense = dayList.filter { it.isExpense }.sumOf { it.amountInCents }
                val dayIncome = dayList.filter { !it.isExpense }.sumOf { it.amountInCents }

                item(key = "wheader_$date") {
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
                                text = "${s.expenseShort} ${Formatters.formatCents(dayExpense)}  ${s.incomeShort} ${Formatters.formatCents(dayIncome)}",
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
