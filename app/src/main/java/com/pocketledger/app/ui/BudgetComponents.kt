package com.pocketledger.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.pocketledger.app.data.BillingCycleConfig
import com.pocketledger.app.data.BillingPeriod
import com.pocketledger.app.data.BudgetAlertLevel
import com.pocketledger.app.data.BudgetAlertPayload
import com.pocketledger.app.data.BudgetSummary
import com.pocketledger.app.data.CategoryBudgetStatus
import com.pocketledger.app.data.TransactionEntity
import com.pocketledger.app.ui.theme.LocalLedgerColors
import java.time.LocalDate
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BillingCycleDialog(
    currentConfig: BillingCycleConfig,
    onDismiss: () -> Unit,
    onSave: (isCustomCycle: Boolean, customStartDay: Int) -> Unit
) {
    val colors = LocalLedgerColors.current
    val s = LocalAppStrings.current
    var isCustom by remember(currentConfig) { mutableStateOf(currentConfig.isCustomCycle) }
    var selectedDay by remember(currentConfig) {
        mutableIntStateOf(
            if (currentConfig.customStartDay > 1) currentConfig.customStartDay else 15
        )
    }

    val previewStartDay = if (isCustom) selectedDay else 1
    val previewPeriod = remember(previewStartDay) {
        BillingPeriod.containing(LocalDate.now(), previewStartDay)
    }
    val quickDays = listOf(5, 10, 15, 20, 25)

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Filled.DateRange,
                contentDescription = null,
                tint = colors.brandAccent,
                modifier = Modifier.size(28.dp)
            )
        },
        title = {
            Text(
                text = s.billingCycleModeTitle,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = s.billingCycleChoosePrompt,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = !isCustom,
                        onClick = { isCustom = false },
                        label = {
                            Text(
                                text = s.fixedFirstDay,
                                fontWeight = if (!isCustom) FontWeight.SemiBold else FontWeight.Normal
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )

                    FilterChip(
                        selected = isCustom,
                        onClick = { isCustom = true },
                        label = {
                            Text(
                                text = s.customStartDay,
                                fontWeight = if (isCustom) FontWeight.SemiBold else FontWeight.Normal
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                if (isCustom) {
                    Text(
                        text = s.quickPaydayPresets,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        quickDays.forEach { d ->
                            FilterChip(
                                selected = selectedDay == d,
                                onClick = { selectedDay = d },
                                label = { Text(s.dayOfMonthChip(d)) }
                            )
                        }
                    }

                    Text(
                        text = s.pickExactDayPrompt,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        (2..31).forEach { day ->
                            FilterChip(
                                selected = selectedDay == day,
                                onClick = { selectedDay = day },
                                label = { Text("$day") }
                            )
                        }
                    }

                    if (selectedDay >= 29) {
                        Text(
                            text = s.shortMonthNote(selectedDay),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.metricTileBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = s.currentModeSummary(isCustom, selectedDay),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.brandAccent
                        )
                        Text(
                            text = s.periodRangeSummary(
                                Formatters.formatPeriodRange(previewPeriod),
                                previewPeriod.totalDays
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(isCustom, if (isCustom) selectedDay else 1) }
            ) {
                Text(s.applyConfirm, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(s.cancel)
            }
        }
    )
}

@Composable
fun MonthlyBudgetCard(
    summary: BudgetSummary,
    onEditClick: () -> Unit
) {
    val colors = LocalLedgerColors.current
    val s = LocalAppStrings.current
    val isWarning = summary.alertLevel == BudgetAlertLevel.WARNING
    val isExceeded = summary.alertLevel == BudgetAlertLevel.EXCEEDED

    val containerColor = when (summary.alertLevel) {
        BudgetAlertLevel.EXCEEDED -> colors.expenseSoftBg
        BudgetAlertLevel.WARNING -> colors.warningSoftBg
        else -> MaterialTheme.colorScheme.surface
    }
    val metricBoxColor = when (summary.alertLevel) {
        BudgetAlertLevel.EXCEEDED, BudgetAlertLevel.WARNING -> colors.metricTileOnAlertBg
        else -> colors.metricTileBg
    }
    val accentColor = when (summary.alertLevel) {
        BudgetAlertLevel.EXCEEDED -> colors.expense
        BudgetAlertLevel.WARNING -> colors.warning
        BudgetAlertLevel.SAFE -> colors.income
        BudgetAlertLevel.NONE -> colors.brandAccent
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onEditClick)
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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = when (summary.alertLevel) {
                            BudgetAlertLevel.EXCEEDED -> Icons.Filled.Error
                            BudgetAlertLevel.WARNING -> Icons.Filled.Warning
                            BudgetAlertLevel.SAFE -> Icons.Filled.CheckCircle
                            BudgetAlertLevel.NONE -> Icons.Filled.AccountBalanceWallet
                        },
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = s.monthlyBudgetCardTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isWarning) colors.warningText else MaterialTheme.colorScheme.onSurface
                    )
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = accentColor.copy(alpha = 0.14f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Tune,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (summary.hasBudget) s.adjust else s.goSet,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = accentColor
                        )
                    }
                }
            }

            if (!summary.hasBudget) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = s.budgetEmptyHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            } else {
                Spacer(modifier = Modifier.height(12.dp))

                val percentStr = String.format(Locale.US, "%.1f%%", summary.usagePercent)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column {
                        Text(
                            text = if (isExceeded) s.exceededLabel else s.remainingAvailableLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isWarning) colors.warningText else colors.textSecondary
                        )
                        Text(
                            text = if (isExceeded) {
                                Formatters.formatCents(-summary.remainingInCents)
                            } else {
                                Formatters.formatCents(summary.remainingInCents)
                            },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = accentColor
                        )
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = s.budgetUsedSummary(percentStr, summary.warningThresholdPercent),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = accentColor
                        )
                        Text(
                            text = "${Formatters.formatCents(summary.spentInCents)} / ${Formatters.formatCents(summary.budgetInCents)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isWarning) colors.warningText else colors.textSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                LinearProgressIndicator(
                    progress = { summary.usageRatio.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(50)),
                    color = accentColor,
                    trackColor = accentColor.copy(alpha = 0.18f)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            val elapsedCaption = s.elapsedDaysTag(summary)

            val remainingDailyValue = when {
                !summary.hasBudget -> s.notSet
                summary.isPastMonth -> s.ended
                else -> Formatters.formatCents(summary.remainingDailyAvailableInCents ?: 0L)
            }
            val remainingDailyCaption = s.remainingDaysSub(summary)
            val remainingDailyColor = when {
                !summary.hasBudget || summary.isPastMonth -> colors.textSecondary
                isExceeded -> colors.expense
                isWarning -> colors.warningText
                else -> colors.brandAccent
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DailyQuotaMetricTile(
                    label = s.dailyUsedLabel,
                    value = Formatters.formatCents(summary.dailyAverageSpentInCents),
                    caption = elapsedCaption,
                    valueColor = MaterialTheme.colorScheme.onSurface,
                    backgroundColor = metricBoxColor,
                    modifier = Modifier.weight(1f)
                )

                DailyQuotaMetricTile(
                    label = s.dailyAvailLabel,
                    value = remainingDailyValue,
                    caption = remainingDailyCaption,
                    valueColor = remainingDailyColor,
                    backgroundColor = metricBoxColor,
                    modifier = Modifier.weight(1f)
                )
            }

            if (isWarning || isExceeded) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = if (isExceeded) {
                        s.budgetExceededBanner
                    } else {
                        s.budgetWarningBanner(summary.warningThresholdPercent)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = if (isExceeded) colors.expense else colors.warningText
                )
            }
        }
    }
}

@Composable
fun CategoryBudgetsCard(
    statuses: List<CategoryBudgetStatus>,
    onAddClick: () -> Unit,
    onEditStatusClick: (CategoryBudgetStatus) -> Unit
) {
    val colors = LocalLedgerColors.current
    val s = LocalAppStrings.current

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
                    text = s.categoryBudgetsTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = colors.brandAccent.copy(alpha = 0.14f),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onAddClick)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = null,
                            tint = colors.brandAccent,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = s.addLimit,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.brandAccent
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (statuses.isEmpty()) {
                Text(
                    text = s.categoryBudgetsHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            } else {
                statuses.forEachIndexed { index, st ->
                    val barColor = when (st.alertLevel) {
                        BudgetAlertLevel.EXCEEDED -> colors.expense
                        BudgetAlertLevel.WARNING -> colors.warning
                        else -> colors.brandAccent
                    }
                    val pctText = String.format(Locale.US, "%.0f%%", st.usagePercent)

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onEditStatusClick(st) }
                            .padding(vertical = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Categories.iconFor(st.category, TransactionEntity.TYPE_EXPENSE),
                                contentDescription = null,
                                tint = barColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = s.categoryDisplayName(st.category),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${Formatters.formatCents(st.spentInCents)} / ${Formatters.formatCents(st.budgetInCents)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textSecondary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (st.alertLevel == BudgetAlertLevel.EXCEEDED) s.overLimitShort else pctText,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = barColor
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        LinearProgressIndicator(
                            progress = { st.usageRatio.coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(50)),
                            color = barColor,
                            trackColor = barColor.copy(alpha = 0.16f)
                        )
                    }

                    if (index < statuses.lastIndex) {
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CategoryBudgetDialog(
    expenseCategories: List<String>,
    editingStatus: CategoryBudgetStatus?,
    onDismiss: () -> Unit,
    onSave: (category: String, budgetInCents: Long) -> Unit,
    onRemove: (category: String) -> Unit
) {
    val colors = LocalLedgerColors.current
    val s = LocalAppStrings.current
    val currency = LocalAppCurrency.current
    var selectedCategory by remember(editingStatus, expenseCategories) {
        mutableStateOf(
            editingStatus?.category ?: expenseCategories.firstOrNull().orEmpty()
        )
    }
    var amountText by remember(editingStatus, currency) {
        mutableStateOf(
            if (editingStatus != null) {
                if (currency.decimals == 0 && editingStatus.budgetInCents % 100L == 0L) {
                    (editingStatus.budgetInCents / 100L).toString()
                } else {
                    String.format(Locale.US, "%.2f", editingStatus.budgetInCents / 100.0)
                }
            } else {
                ""
            }
        )
    }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (editingStatus == null) s.addCategoryBudgetTitle else s.editCategoryBudgetTitle(editingStatus.category),
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (editingStatus == null) {
                    Text(
                        text = s.pickExpenseCat,
                        style = MaterialTheme.typography.labelLarge
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        expenseCategories.forEach { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = {
                                    selectedCategory = cat
                                    errorMessage = null
                                },
                                label = { Text(s.categoryDisplayName(cat)) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { raw ->
                        val filtered = raw.filter { it.isDigit() || it == '.' }
                        val dotCount = filtered.count { it == '.' }
                        val decimalsValid = if (dotCount == 1) {
                            filtered.substringAfter('.').length <= 2
                        } else {
                            dotCount == 0
                        }
                        if (decimalsValid && filtered.length <= 12) {
                            amountText = filtered
                            errorMessage = null
                        }
                    },
                    label = { Text(s.categoryLimitLabel) },
                    prefix = { Text("${currency.symbol} ", fontWeight = FontWeight.Bold) },
                    placeholder = { Text(s.categoryLimitPlaceholder) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )

                if (errorMessage != null) {
                    Text(
                        text = errorMessage!!,
                        color = colors.expense,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val cents = Formatters.parseYuanToCents(amountText)
                    when {
                        selectedCategory.isBlank() -> errorMessage = s.pickCategoryShortErr
                        cents == null -> errorMessage = s.enterPositiveBudgetErr
                        else -> onSave(selectedCategory, cents)
                    }
                }
            ) {
                Text(s.save, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            Row {
                if (editingStatus != null) {
                    TextButton(onClick = { onRemove(editingStatus.category) }) {
                        Text(s.deleteLimit, color = colors.expense)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text(s.cancel)
                }
            }
        }
    )
}

@Composable
private fun DailyQuotaMetricTile(
    label: String,
    value: String,
    caption: String,
    valueColor: Color,
    backgroundColor: Color,
    modifier: Modifier = Modifier
) {
    val colors = LocalLedgerColors.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = backgroundColor,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = valueColor
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = caption,
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary
            )
        }
    }
}

@Composable
fun CompactBudgetAlertBanner(
    summary: BudgetSummary,
    onClick: () -> Unit
) {
    if (!summary.hasBudget) return

    val colors = LocalLedgerColors.current
    val s = LocalAppStrings.current
    val isExceeded = summary.alertLevel == BudgetAlertLevel.EXCEEDED
    val isWarning = summary.alertLevel == BudgetAlertLevel.WARNING

    val bgColor = when (summary.alertLevel) {
        BudgetAlertLevel.EXCEEDED -> colors.expenseSoftBg
        BudgetAlertLevel.WARNING -> colors.warningSoftBg
        else -> MaterialTheme.colorScheme.surface
    }
    val titleColor = when (summary.alertLevel) {
        BudgetAlertLevel.EXCEEDED -> colors.expense
        BudgetAlertLevel.WARNING -> colors.warningText
        else -> MaterialTheme.colorScheme.onSurface
    }
    val iconTint = when (summary.alertLevel) {
        BudgetAlertLevel.EXCEEDED -> colors.expense
        BudgetAlertLevel.WARNING -> colors.warning
        else -> colors.brandAccent
    }

    val percentStr = String.format(Locale.US, "%.1f%%", summary.usagePercent)
    val periodLabel = Formatters.formatPeriodTitle(summary.period)
    val headline = s.compactBudgetBannerText(periodLabel, summary, percentStr)

    val dailyUsedStr = Formatters.formatCents(summary.dailyAverageSpentInCents)
    val dailyAvailStr = when {
        summary.isPastMonth -> s.ended
        summary.remainingDailyAvailableInCents != null -> {
            "${Formatters.formatCents(summary.remainingDailyAvailableInCents!!)} (${s.remainingDaysSub(summary)})"
        }
        else -> "-"
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = bgColor),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = when (summary.alertLevel) {
                    BudgetAlertLevel.EXCEEDED -> Icons.Filled.Error
                    BudgetAlertLevel.WARNING -> Icons.Filled.NotificationsActive
                    else -> Icons.Filled.AccountBalanceWallet
                },
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = headline,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = titleColor
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${s.dailyUsedLabel}: $dailyUsedStr  ·  ${s.dailyAvailLabel}: $dailyAvailStr",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isWarning) colors.warningText else colors.textSecondary
                )
            }
        }
    }
}

@Composable
fun BudgetSettingDialog(
    summary: BudgetSummary,
    onDismiss: () -> Unit,
    onSave: (budgetInCents: Long, warningThresholdPercent: Int, applyAsDefault: Boolean) -> Unit,
    onClear: (clearDefault: Boolean) -> Unit
) {
    val colors = LocalLedgerColors.current
    val s = LocalAppStrings.current
    val currency = LocalAppCurrency.current
    var amountText by remember(summary, currency) {
        mutableStateOf(
            if (summary.hasBudget) {
                if (currency.decimals == 0 && summary.budgetInCents % 100L == 0L) {
                    (summary.budgetInCents / 100L).toString()
                } else {
                    String.format(Locale.US, "%.2f", summary.budgetInCents / 100.0)
                }
            } else {
                ""
            }
        )
    }
    var thresholdPercent by remember(summary) {
        mutableIntStateOf(summary.warningThresholdPercent)
    }
    var applyAsDefault by remember(summary) {
        mutableStateOf(!summary.isCustomForMonth)
    }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val thresholdOptions = listOf(70, 80, 90)
    val previewCents = Formatters.parseYuanToCents(amountText)
    val previewDaily = if (previewCents != null) {
        (previewCents + summary.totalDaysInMonth / 2L) / summary.totalDaysInMonth.toLong()
    } else {
        null
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = s.budgetSettingTitle(Formatters.formatPeriodTitle(summary.period)),
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { raw ->
                        val filtered = raw.filter { it.isDigit() || it == '.' }
                        val dotCount = filtered.count { it == '.' }
                        val decimalsValid = if (dotCount == 1) {
                            filtered.substringAfter('.').length <= 2
                        } else {
                            dotCount == 0
                        }
                        if (decimalsValid && filtered.length <= 12) {
                            amountText = filtered
                            errorMessage = null
                        }
                    },
                    label = { Text(s.cycleExpenseBudgetLabel) },
                    prefix = { Text("${currency.symbol} ", fontWeight = FontWeight.Bold) },
                    placeholder = { Text(s.budgetPlaceholder) },
                    supportingText = if (previewDaily != null) {
                        {
                            Text(
                                text = s.dailyBudgetPreview(
                                    summary.totalDaysInMonth,
                                    Formatters.formatCents(previewDaily)
                                )
                            )
                        }
                    } else {
                        null
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = s.warningRatioLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    thresholdOptions.forEach { pct ->
                        FilterChip(
                            selected = thresholdPercent == pct,
                            onClick = { thresholdPercent = pct },
                            label = { Text("$pct%") }
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { applyAsDefault = !applyAsDefault },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = applyAsDefault,
                        onCheckedChange = { applyAsDefault = it }
                    )
                    Text(
                        text = s.applyAsDefaultBudget,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                if (errorMessage != null) {
                    Text(
                        text = errorMessage!!,
                        color = colors.expense,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val cents = Formatters.parseYuanToCents(amountText)
                    if (cents == null) {
                        errorMessage = s.enterPositiveBudgetErr
                    } else {
                        onSave(cents, thresholdPercent, applyAsDefault)
                    }
                }
            ) {
                Text(s.save, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            Row {
                if (summary.hasBudget) {
                    TextButton(onClick = { onClear(applyAsDefault) }) {
                        Text(s.disableBudget, color = colors.expense)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text(s.cancel)
                }
            }
        }
    )
}

@Composable
fun BudgetAlertDialog(
    payload: BudgetAlertPayload,
    onDismiss: () -> Unit
) {
    val colors = LocalLedgerColors.current
    val s = LocalAppStrings.current
    val monthSummary = payload.monthSummary
    val catAlert = payload.categoryAlert

    val isExceeded = monthSummary?.alertLevel == BudgetAlertLevel.EXCEEDED ||
        catAlert?.alertLevel == BudgetAlertLevel.EXCEEDED

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = if (isExceeded) Icons.Filled.Error else Icons.Filled.Warning,
                contentDescription = null,
                tint = if (isExceeded) colors.expense else colors.warning,
                modifier = Modifier.size(32.dp)
            )
        },
        title = {
            Text(
                text = if (isExceeded) s.budgetAlertExceededTitle else s.budgetAlertWarningTitle,
                fontWeight = FontWeight.Bold,
                color = if (isExceeded) colors.expense else colors.warningText
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (monthSummary != null) {
                    val pctInt = monthSummary.usagePercent.toInt()
                    Text(
                        text = s.budgetAlertMonthSummary(monthSummary, pctInt),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    val detailLine = s.budgetAlertMonthDetail(monthSummary)
                    Text(
                        text = detailLine,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (monthSummary.alertLevel == BudgetAlertLevel.EXCEEDED) colors.expense else colors.warningText
                    )
                }

                if (catAlert != null) {
                    val pctInt = catAlert.usagePercent.toInt()
                    Text(
                        text = s.budgetAlertCatSummary(catAlert, pctInt),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (catAlert.alertLevel == BudgetAlertLevel.EXCEEDED) colors.expense else colors.warningText
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(s.gotIt, fontWeight = FontWeight.SemiBold)
            }
        }
    )
}
