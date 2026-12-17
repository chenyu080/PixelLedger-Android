package com.pocketledger.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.pocketledger.app.data.BillingCycleConfig
import com.pocketledger.app.data.BillingPeriod
import com.pocketledger.app.data.TransactionEntity
import com.pocketledger.app.ui.theme.LocalLedgerColors
import java.time.LocalDate
import java.time.ZoneId

private enum class SearchPeriod {
    ALL,
    CURRENT_PERIOD,
    LAST_30_DAYS,
    THIS_YEAR
}

private enum class SearchTypeFilter {
    ALL,
    EXPENSE,
    INCOME
}

@Composable
fun SearchScreen(
    allTransactions: List<TransactionEntity>,
    billingCycleConfig: BillingCycleConfig,
    expenseCategories: List<String>,
    incomeCategories: List<String>,
    onTransactionClick: (TransactionEntity) -> Unit
) {
    val colors = LocalLedgerColors.current
    val s = LocalAppStrings.current
    val currency = LocalAppCurrency.current

    var keyword by remember { mutableStateOf("") }
    var typeFilter by remember { mutableStateOf(SearchTypeFilter.ALL) }
    var periodFilter by remember { mutableStateOf(SearchPeriod.ALL) }
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    var minAmountText by remember { mutableStateOf("") }
    var maxAmountText by remember { mutableStateOf("") }
    var showAdvancedAmount by remember { mutableStateOf(false) }

    val availableCategories = remember(typeFilter, expenseCategories, incomeCategories, allTransactions) {
        val base = when (typeFilter) {
            SearchTypeFilter.EXPENSE -> expenseCategories
            SearchTypeFilter.INCOME -> incomeCategories
            SearchTypeFilter.ALL -> (expenseCategories + incomeCategories)
        }
        val fromHistory = allTransactions
            .filter {
                when (typeFilter) {
                    SearchTypeFilter.EXPENSE -> it.isExpense
                    SearchTypeFilter.INCOME -> !it.isExpense
                    SearchTypeFilter.ALL -> true
                }
            }
            .map { it.category }
        (base + fromHistory).distinct()
    }

    val filtered = remember(
        s,
        allTransactions,
        billingCycleConfig,
        keyword,
        typeFilter,
        periodFilter,
        selectedCategory,
        minAmountText,
        maxAmountText
    ) {
        val zone = ZoneId.systemDefault()
        val now = LocalDate.now()
        val currentPeriodRange = BillingPeriod.containing(
            now,
            billingCycleConfig.effectiveStartDay
        ).rangeMillis(zone)

        val minCents = Formatters.parseYuanToCents(minAmountText)
        val maxCents = Formatters.parseYuanToCents(maxAmountText)
        val q = keyword.trim().lowercase()

        allTransactions.filter { tx ->
            val matchType = when (typeFilter) {
                SearchTypeFilter.ALL -> true
                SearchTypeFilter.EXPENSE -> tx.isExpense
                SearchTypeFilter.INCOME -> !tx.isExpense
            }
            val matchPeriod = when (periodFilter) {
                SearchPeriod.ALL -> true
                SearchPeriod.CURRENT_PERIOD -> tx.timestamp >= currentPeriodRange.first && tx.timestamp < currentPeriodRange.second
                SearchPeriod.LAST_30_DAYS -> tx.timestamp >= now.minusDays(29).atStartOfDay(zone).toInstant().toEpochMilli()
                SearchPeriod.THIS_YEAR -> tx.timestamp >= LocalDate.of(now.year, 1, 1).atStartOfDay(zone).toInstant().toEpochMilli()
            }
            val matchCategory = selectedCategory == null || tx.category == selectedCategory
            val matchMin = minCents == null || tx.amountInCents >= minCents
            val matchMax = maxCents == null || tx.amountInCents <= maxCents
            val matchKeyword = q.isEmpty() ||
                tx.category.lowercase().contains(q) ||
                s.categoryDisplayName(tx.category).lowercase().contains(q) ||
                tx.note.lowercase().contains(q)

            matchType && matchPeriod && matchCategory && matchMin && matchMax && matchKeyword
        }
    }

    val filteredExpense = remember(filtered) {
        filtered.filter { it.isExpense }.sumOf { it.amountInCents }
    }
    val filteredIncome = remember(filtered) {
        filtered.filter { !it.isExpense }.sumOf { it.amountInCents }
    }

    val hasAnyFilter = keyword.isNotBlank() ||
        typeFilter != SearchTypeFilter.ALL ||
        periodFilter != SearchPeriod.ALL ||
        selectedCategory != null ||
        minAmountText.isNotBlank() ||
        maxAmountText.isNotBlank()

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
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = keyword,
                        onValueChange = { keyword = it },
                        placeholder = { Text(s.searchPlaceholder) },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        trailingIcon = {
                            if (keyword.isNotEmpty()) {
                                IconButton(onClick = { keyword = "" }) {
                                    Icon(Icons.Filled.Clear, contentDescription = s.clearText)
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            SearchTypeFilter.entries.forEach { option ->
                                val typeLabel = when (option) {
                                    SearchTypeFilter.ALL -> s.filterAll
                                    SearchTypeFilter.EXPENSE -> s.filterExpenseOnly
                                    SearchTypeFilter.INCOME -> s.filterIncomeOnly
                                }
                                FilterChip(
                                    selected = typeFilter == option,
                                    onClick = {
                                        typeFilter = option
                                        if (selectedCategory != null && selectedCategory !in availableCategories) {
                                            selectedCategory = null
                                        }
                                    },
                                    label = { Text(typeLabel) }
                                )
                            }
                        }

                        IconButton(onClick = { showAdvancedAmount = !showAdvancedAmount }) {
                            Icon(
                                imageVector = Icons.Filled.FilterList,
                                contentDescription = s.amountFilterDesc,
                                tint = if (showAdvancedAmount || minAmountText.isNotBlank() || maxAmountText.isNotBlank()) {
                                    colors.brandAccent
                                } else {
                                    colors.textSecondary
                                }
                            )
                        }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(SearchPeriod.entries) { period ->
                            val label = when (period) {
                                SearchPeriod.ALL -> s.searchPeriodAll
                                SearchPeriod.CURRENT_PERIOD -> if (billingCycleConfig.isCustomCycle) s.searchPeriodCycle else s.searchPeriodMonth
                                SearchPeriod.LAST_30_DAYS -> s.searchPeriod30Days
                                SearchPeriod.THIS_YEAR -> s.searchPeriodThisYear
                            }
                            FilterChip(
                                selected = periodFilter == period,
                                onClick = { periodFilter = period },
                                label = { Text(label) }
                            )
                        }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item {
                            FilterChip(
                                selected = selectedCategory == null,
                                onClick = { selectedCategory = null },
                                label = { Text(s.allCategories) }
                            )
                        }
                        items(availableCategories) { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = {
                                    selectedCategory = if (selectedCategory == cat) null else cat
                                },
                                label = { Text(s.categoryDisplayName(cat)) }
                            )
                        }
                    }

                    if (showAdvancedAmount) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = minAmountText,
                                onValueChange = { raw ->
                                    val filteredVal = raw.filter { it.isDigit() || it == '.' }
                                    if (filteredVal.count { it == '.' } <= 1 && filteredVal.length <= 10) {
                                        minAmountText = filteredVal
                                    }
                                },
                                label = { Text(s.minAmount) },
                                prefix = { Text(currency.symbol) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = maxAmountText,
                                onValueChange = { raw ->
                                    val filteredVal = raw.filter { it.isDigit() || it == '.' }
                                    if (filteredVal.count { it == '.' } <= 1 && filteredVal.length <= 10) {
                                        maxAmountText = filteredVal
                                    }
                                },
                                label = { Text(s.maxAmount) },
                                prefix = { Text(currency.symbol) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    if (hasAnyFilter) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(
                                onClick = {
                                    keyword = ""
                                    typeFilter = SearchTypeFilter.ALL
                                    periodFilter = SearchPeriod.ALL
                                    selectedCategory = null
                                    minAmountText = ""
                                    maxAmountText = ""
                                }
                            ) {
                                Text(s.resetAllFilters)
                            }
                        }
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = s.matchedCount(filtered.size),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "${s.expenseShort} ${Formatters.formatCents(filteredExpense)}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.expense
                        )
                        Text(
                            text = "${s.incomeShort} ${Formatters.formatCents(filteredIncome)}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.income
                        )
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyBillCard(
                    message = s.emptySearchTitle,
                    subMessage = s.emptySearchSub
                )
            }
        } else {
            items(filtered, key = { it.id }) { tx ->
                TransactionRowCard(
                    transaction = tx,
                    showFullDate = true,
                    onClick = { onTransactionClick(tx) }
                )
            }
        }
    }
}
