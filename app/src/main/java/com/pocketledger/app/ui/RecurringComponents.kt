package com.pocketledger.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pocketledger.app.data.DueRecurringOccurrence
import com.pocketledger.app.data.RecurringBill
import com.pocketledger.app.data.RecurringFrequency
import com.pocketledger.app.data.RecurringSchedule
import com.pocketledger.app.data.TransactionEntity
import com.pocketledger.app.ui.theme.LocalLedgerColors
import java.time.LocalDate
import java.util.Locale
import java.util.UUID

@Composable
fun RecurringBillsDialog(
    bills: List<RecurringBill>,
    expenseCategories: List<String>,
    incomeCategories: List<String>,
    onDismiss: () -> Unit,
    onUpsert: (RecurringBill) -> Unit,
    onDelete: (String) -> Unit,
    onPostNow: (RecurringBill) -> Unit
) {
    val colors = LocalLedgerColors.current
    var editingBill by remember { mutableStateOf<RecurringBill?>(null) }
    var showEditor by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Filled.EventRepeat,
                contentDescription = null,
                tint = colors.brandAccent,
                modifier = Modifier.size(28.dp)
            )
        },
        title = {
            Text(
                text = "周期性固定账单",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        editingBill = null
                        showEditor = true
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("添加周期账单（房租/话费/会员等）")
                }

                if (bills.isEmpty()) {
                    Text(
                        text = "还没有设置周期性账单。添加后可选择「到期自动入账」或「打开 App 弹窗一键确认」。",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                } else {
                    bills.forEach { bill ->
                        val amountColor = if (bill.isExpense) colors.expense else colors.income
                        val sign = if (bill.isExpense) "-" else "+"

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colors.metricTileBg,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    editingBill = bill
                                    showEditor = true
                                }
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = bill.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${bill.category} · ${bill.scheduleLabel()} · ${if (bill.autoPost) "自动入账" else "弹窗确认"}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.textSecondary
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "$sign${Formatters.formatCents(bill.amountInCents)}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = amountColor
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "下次执行：${Formatters.formatDate(bill.nextDueDate)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textSecondary
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        TextButton(onClick = { onPostNow(bill) }) {
                                            Text("立即记一笔", style = MaterialTheme.typography.labelSmall)
                                        }
                                        Switch(
                                            checked = bill.enabled,
                                            onCheckedChange = { checked ->
                                                onUpsert(bill.copy(enabled = checked))
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("完成", fontWeight = FontWeight.SemiBold)
            }
        }
    )

    if (showEditor) {
        RecurringBillEditorDialog(
            editingBill = editingBill,
            expenseCategories = expenseCategories,
            incomeCategories = incomeCategories,
            onDismiss = {
                showEditor = false
                editingBill = null
            },
            onSave = { saved ->
                onUpsert(saved)
                showEditor = false
                editingBill = null
            },
            onDelete = { id ->
                onDelete(id)
                showEditor = false
                editingBill = null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RecurringBillEditorDialog(
    editingBill: RecurringBill?,
    expenseCategories: List<String>,
    incomeCategories: List<String>,
    onDismiss: () -> Unit,
    onSave: (RecurringBill) -> Unit,
    onDelete: (String) -> Unit
) {
    val colors = LocalLedgerColors.current
    var title by remember(editingBill) { mutableStateOf(editingBill?.title.orEmpty()) }
    var type by remember(editingBill) { mutableStateOf(editingBill?.type ?: TransactionEntity.TYPE_EXPENSE) }
    var amountText by remember(editingBill) {
        mutableStateOf(
            if (editingBill != null) {
                String.format(Locale.US, "%.2f", editingBill.amountInCents / 100.0)
            } else {
                ""
            }
        )
    }
    val cats = if (type == TransactionEntity.TYPE_EXPENSE) expenseCategories else incomeCategories
    var selectedCategory by remember(editingBill, type) {
        mutableStateOf(
            editingBill?.takeIf { it.type == type }?.category ?: cats.firstOrNull().orEmpty()
        )
    }
    var frequency by remember(editingBill) {
        mutableStateOf(editingBill?.frequency ?: RecurringFrequency.MONTHLY)
    }
    var dayOfPeriod by remember(editingBill) {
        mutableIntStateOf(editingBill?.dayOfPeriod ?: 1)
    }
    var autoPost by remember(editingBill) {
        mutableStateOf(editingBill?.autoPost ?: false)
    }
    var note by remember(editingBill) { mutableStateOf(editingBill?.note.orEmpty()) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val weekLabels = listOf("周一", "周二", "周三", "周四", "周五", "周六", "周日")
    val quickMonthDays = listOf(1, 5, 10, 15, 20, 25, 28)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (editingBill == null) "新增周期固定账单" else "编辑周期固定账单",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = type == TransactionEntity.TYPE_EXPENSE,
                        onClick = {
                            type = TransactionEntity.TYPE_EXPENSE
                            selectedCategory = expenseCategories.firstOrNull().orEmpty()
                        },
                        label = { Text("固定支出") },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = type == TransactionEntity.TYPE_INCOME,
                        onClick = {
                            type = TransactionEntity.TYPE_INCOME
                            selectedCategory = incomeCategories.firstOrNull().orEmpty()
                        },
                        label = { Text("固定收入") },
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 20) title = it },
                    label = { Text("名称") },
                    placeholder = { Text("如：房租、话费、会员订阅、生活费") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { raw ->
                        val filtered = raw.filter { it.isDigit() || it == '.' }
                        if (filtered.count { it == '.' } <= 1 && filtered.length <= 12) {
                            amountText = filtered
                            errorMessage = null
                        }
                    },
                    label = { Text("每期金额") },
                    prefix = { Text("¥ ", fontWeight = FontWeight.Bold) },
                    placeholder = { Text("0.00") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )

                Text(text = "分类", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    cats.forEach { c ->
                        FilterChip(
                            selected = selectedCategory == c,
                            onClick = { selectedCategory = c },
                            label = { Text(c) }
                        )
                    }
                }

                Text(text = "重复周期", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RecurringFrequency.entries.forEach { freq ->
                        FilterChip(
                            selected = frequency == freq,
                            onClick = {
                                frequency = freq
                                dayOfPeriod = if (freq == RecurringFrequency.WEEKLY) {
                                    dayOfPeriod.coerceIn(1, 7)
                                } else {
                                    dayOfPeriod.coerceIn(1, 31)
                                }
                            },
                            label = { Text(freq.label) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                if (frequency == RecurringFrequency.WEEKLY) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        weekLabels.forEachIndexed { index, label ->
                            val d = index + 1
                            FilterChip(
                                selected = dayOfPeriod == d,
                                onClick = { dayOfPeriod = d },
                                label = { Text(label) }
                            )
                        }
                    }
                } else {
                    Text(
                        text = "每月执行日期（当前：每月 ${dayOfPeriod} 日）",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        quickMonthDays.forEach { d ->
                            FilterChip(
                                selected = dayOfPeriod == d,
                                onClick = { dayOfPeriod = d },
                                label = { Text("${d}日") }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { dayOfPeriod = (dayOfPeriod - 1).coerceAtLeast(1) },
                            modifier = Modifier.weight(1f)
                        ) { Text("-1 天") }
                        Text(
                            text = "${dayOfPeriod}日",
                            fontWeight = FontWeight.Bold
                        )
                        OutlinedButton(
                            onClick = { dayOfPeriod = (dayOfPeriod + 1).coerceAtMost(31) },
                            modifier = Modifier.weight(1f)
                        ) { Text("+1 天") }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { autoPost = !autoPost },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = autoPost, onCheckedChange = { autoPost = it })
                    Column {
                        Text(text = "到期自动入账", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = "关闭则在到期打开 App 时弹窗提示一键确认",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary
                        )
                    }
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { if (it.length <= 50) note = it },
                    label = { Text("备注（选填）") },
                    singleLine = true,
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
                    val cleanTitle = title.trim().ifEmpty { selectedCategory }
                    if (cents == null) {
                        errorMessage = "请输入大于 0 的有效金额"
                    } else if (selectedCategory.isBlank()) {
                        errorMessage = "请选择分类"
                    } else {
                        val safeDay = if (frequency == RecurringFrequency.WEEKLY) {
                            dayOfPeriod.coerceIn(1, 7)
                        } else {
                            dayOfPeriod.coerceIn(1, 31)
                        }
                        val nextDue = if (editingBill != null &&
                            editingBill.frequency == frequency &&
                            editingBill.dayOfPeriod == safeDay
                        ) {
                            editingBill.nextDueDateEpochDay
                        } else {
                            RecurringSchedule.firstDueDate(
                                frequency = frequency,
                                dayOfPeriod = safeDay,
                                today = LocalDate.now(),
                                includeToday = true
                            ).toEpochDay()
                        }
                        onSave(
                            RecurringBill(
                                id = editingBill?.id ?: UUID.randomUUID().toString(),
                                title = cleanTitle,
                                type = type,
                                amountInCents = cents,
                                category = selectedCategory,
                                note = note.trim().ifEmpty { cleanTitle },
                                frequency = frequency,
                                dayOfPeriod = safeDay,
                                autoPost = autoPost,
                                enabled = editingBill?.enabled ?: true,
                                nextDueDateEpochDay = nextDue
                            )
                        )
                    }
                }
            ) {
                Text("保存", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            Row {
                if (editingBill != null) {
                    TextButton(onClick = { onDelete(editingBill.id) }) {
                        Text("删除", color = colors.expense)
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
fun DueRecurringConfirmDialog(
    dueList: List<DueRecurringOccurrence>,
    onConfirmOne: (DueRecurringOccurrence) -> Unit,
    onSkipOne: (DueRecurringOccurrence) -> Unit,
    onConfirmAll: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalLedgerColors.current

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Filled.EventRepeat,
                contentDescription = null,
                tint = colors.brandAccent,
                modifier = Modifier.size(28.dp)
            )
        },
        title = {
            Text(
                text = "周期账单到期提醒（${dueList.size} 笔）",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                dueList.forEach { item ->
                    val bill = item.bill
                    val amtColor = if (bill.isExpense) colors.expense else colors.income
                    val sign = if (bill.isExpense) "-" else "+"

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.metricTileBg,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = bill.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "${Formatters.formatDate(item.dueDate)} · ${bill.category}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textSecondary
                                    )
                                }
                                Text(
                                    text = "$sign${Formatters.formatCents(bill.amountInCents)}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = amtColor
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(onClick = { onSkipOne(item) }) {
                                    Text("跳过本期", color = colors.textSecondary)
                                }
                                TextButton(onClick = { onConfirmOne(item) }) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("确认入账", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirmAll) {
                Text("一键全部入账", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("稍后处理")
            }
        }
    )
}
