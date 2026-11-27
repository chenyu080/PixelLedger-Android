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
                text = "账期计算模式",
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
                    text = "选择每个月账单与预算的起止统计方式：",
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
                                text = "固定每月1日开始",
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
                                text = "自定义起始日",
                                fontWeight = if (isCustom) FontWeight.SemiBold else FontWeight.Normal
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                if (isCustom) {
                    Text(
                        text = "常用发薪日 / 账单日快捷选择：",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        quickDays.forEach { d ->
                            FilterChip(
                                selected = selectedDay == d,
                                onClick = { selectedDay = d },
                                label = { Text("${d}日") }
                            )
                        }
                    }

                    Text(
                        text = "或选择每月具体起始日（2日 ~ 31日）：",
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
                            text = "注：遇到 2 月等没有 ${selectedDay} 日的月份，将自动从该月最后一天起算。",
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
                            text = if (!isCustom) {
                                "当前模式：自然月（每月 1 日 - 月末）"
                            } else {
                                "当前模式：每月 ${selectedDay} 日开始计算"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.brandAccent
                        )
                        Text(
                            text = "本账期范围：${Formatters.formatPeriodRange(previewPeriod)}（共 ${previewPeriod.totalDays} 天）",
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
                Text("确定应用", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消")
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
                        text = "账期总预算与日均额度",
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
                            text = if (summary.hasBudget) "调整" else "去设置",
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
                    text = "设置每期支出上限和预警线（如 80%），实时查看剩余日均可使用额度并在快超支时提醒。",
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
                            text = if (isExceeded) "已超支" else "本期剩余可用",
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
                            text = "已用 $percentStr（预警线 ${summary.warningThresholdPercent}%）",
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

            val elapsedCaption = when {
                summary.isCurrentMonth -> "已过 ${summary.elapsedDays} 天"
                summary.isPastMonth -> "全期 ${summary.totalDaysInMonth} 天"
                else -> "尚未开始"
            }

            val remainingDailyValue = when {
                !summary.hasBudget -> "未设置"
                summary.isPastMonth -> "已结束"
                else -> Formatters.formatCents(summary.remainingDailyAvailableInCents ?: 0L)
            }
            val remainingDailyCaption = when {
                !summary.hasBudget -> "设预算后计算"
                summary.isPastMonth -> "该期已结束"
                isExceeded -> "已超支（剩 ${summary.remainingDays} 天）"
                summary.isCurrentMonth -> "含今日剩 ${summary.remainingDays} 天"
                else -> "全期 ${summary.remainingDays} 天"
            }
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
                    label = "日均使用额度",
                    value = Formatters.formatCents(summary.dailyAverageSpentInCents),
                    caption = elapsedCaption,
                    valueColor = MaterialTheme.colorScheme.onSurface,
                    backgroundColor = metricBoxColor,
                    modifier = Modifier.weight(1f)
                )

                DailyQuotaMetricTile(
                    label = "剩余日均可用",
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
                        "本账期支出已超出预算，请注意控制后续消费！"
                    } else {
                        "预算预警：本账期支出已达预警线（${summary.warningThresholdPercent}%），请按剩余日均额度合理安排开销。"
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
                    text = "分类独立预算",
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
                            text = "添加限额",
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
                    text = "可单独为“餐饮”“购物”“娱乐”等消费分类设定每期子上限，超支单独提醒。",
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
                                text = st.category,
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
                                text = if (st.alertLevel == BudgetAlertLevel.EXCEEDED) "超支" else pctText,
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
    var selectedCategory by remember(editingStatus, expenseCategories) {
        mutableStateOf(
            editingStatus?.category ?: expenseCategories.firstOrNull().orEmpty()
        )
    }
    var amountText by remember(editingStatus) {
        mutableStateOf(
            if (editingStatus != null) {
                String.format(Locale.US, "%.2f", editingStatus.budgetInCents / 100.0)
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
                text = if (editingStatus == null) "添加分类独立预算" else "调整「${editingStatus.category}」预算",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (editingStatus == null) {
                    Text(
                        text = "选择消费分类",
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
                                label = { Text(cat) }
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
                    label = { Text("该分类每期限额") },
                    prefix = { Text("¥ ", fontWeight = FontWeight.Bold) },
                    placeholder = { Text("例如：800.00") },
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
                        selectedCategory.isBlank() -> errorMessage = "请选择一个分类"
                        cents == null -> errorMessage = "请输入大于 0 的预算金额"
                        else -> onSave(selectedCategory, cents)
                    }
                }
            ) {
                Text("保存", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            Row {
                if (editingStatus != null) {
                    TextButton(onClick = { onRemove(editingStatus.category) }) {
                        Text("删除限额", color = colors.expense)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("取消")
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
    val headline = when {
        isExceeded -> "${periodLabel}已超支 ${Formatters.formatCents(-summary.remainingInCents)}（已用 $percentStr）"
        isWarning -> "${periodLabel}预算预警：已用 $percentStr，剩余 ${Formatters.formatCents(summary.remainingInCents)}"
        else -> "${periodLabel}预算进度：已用 $percentStr，剩余 ${Formatters.formatCents(summary.remainingInCents)}"
    }

    val dailyUsedStr = Formatters.formatCents(summary.dailyAverageSpentInCents)
    val dailyAvailStr = when {
        summary.isPastMonth -> "本期已结束"
        summary.remainingDailyAvailableInCents != null -> {
            "${Formatters.formatCents(summary.remainingDailyAvailableInCents!!)}/天（剩${summary.remainingDays}天）"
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
                    text = "日均已用 $dailyUsedStr  ·  剩余日均可用 $dailyAvailStr",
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
    var amountText by remember(summary) {
        mutableStateOf(
            if (summary.hasBudget) {
                String.format(Locale.US, "%.2f", summary.budgetInCents / 100.0)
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
                text = "设置 ${Formatters.formatPeriodTitle(summary.period)} 总预算",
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
                    label = { Text("账期支出预算") },
                    prefix = { Text("¥ ", fontWeight = FontWeight.Bold) },
                    placeholder = { Text("例如：2000.00") },
                    supportingText = if (previewDaily != null) {
                        {
                            Text(
                                text = "折合本期（${summary.totalDaysInMonth}天）日均预算约 ${Formatters.formatCents(previewDaily)}/天"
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
                    text = "预警提醒比例（同时适用于总预算与分类预算）",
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
                        text = "设为每期默认预算",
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
                        errorMessage = "请输入大于 0 的预算金额"
                    } else {
                        onSave(cents, thresholdPercent, applyAsDefault)
                    }
                }
            ) {
                Text("保存", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            Row {
                if (summary.hasBudget) {
                    TextButton(onClick = { onClear(applyAsDefault) }) {
                        Text("关闭预算", color = colors.expense)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("取消")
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
                text = if (isExceeded) "预算超支提醒" else "预算预警提醒",
                fontWeight = FontWeight.Bold,
                color = if (isExceeded) colors.expense else colors.warningText
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (monthSummary != null) {
                    val pct = String.format(Locale.US, "%.1f%%", monthSummary.usagePercent)
                    Text(
                        text = "【账期总预算】${Formatters.formatPeriodTitle(monthSummary.period)} 累计支出 ${Formatters.formatCents(monthSummary.spentInCents)} / ${Formatters.formatCents(monthSummary.budgetInCents)}（$pct）。",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    val detailLine = if (monthSummary.alertLevel == BudgetAlertLevel.EXCEEDED) {
                        "已超支 ${Formatters.formatCents(-monthSummary.remainingInCents)}，日均已用 ${Formatters.formatCents(monthSummary.dailyAverageSpentInCents)}/天。"
                    } else {
                        val dailyAvail = monthSummary.remainingDailyAvailableInCents
                        if (dailyAvail != null && monthSummary.remainingDays > 0) {
                            "剩余 ${Formatters.formatCents(monthSummary.remainingInCents)}，余下 ${monthSummary.remainingDays} 天日均可用 ${Formatters.formatCents(dailyAvail)}。"
                        } else {
                            "剩余可用 ${Formatters.formatCents(monthSummary.remainingInCents)}。"
                        }
                    }
                    Text(
                        text = detailLine,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (monthSummary.alertLevel == BudgetAlertLevel.EXCEEDED) colors.expense else colors.warningText
                    )
                }

                if (catAlert != null) {
                    val pct = String.format(Locale.US, "%.1f%%", catAlert.usagePercent)
                    Text(
                        text = "【分类限额 · ${catAlert.category}】本期已用 ${Formatters.formatCents(catAlert.spentInCents)} / ${Formatters.formatCents(catAlert.budgetInCents)}（$pct）。",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (catAlert.alertLevel == BudgetAlertLevel.EXCEEDED) colors.expense else colors.warningText
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("知道了", fontWeight = FontWeight.SemiBold)
            }
        }
    )
}
