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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.pocketledger.app.data.TransactionEntity
import com.pocketledger.app.ui.theme.LocalLedgerColors
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TransactionEditorSheet(
    editingTransaction: TransactionEntity?,
    defaultDate: LocalDate,
    expenseCategories: List<String>,
    incomeCategories: List<String>,
    onQuickAddCategory: (type: String, name: String) -> Boolean,
    onDismiss: () -> Unit,
    onSave: (
        existingId: Long,
        type: String,
        amountInCents: Long,
        category: String,
        note: String,
        timestamp: Long
    ) -> Unit,
    onDelete: ((TransactionEntity) -> Unit)? = null
) {
    val colors = LocalLedgerColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val zone = ZoneId.systemDefault()

    val initialDateTime = remember(editingTransaction, defaultDate) {
        if (editingTransaction != null) {
            LocalDateTime.ofInstant(Instant.ofEpochMilli(editingTransaction.timestamp), zone)
        } else {
            LocalDateTime.of(defaultDate, LocalTime.now())
        }
    }

    var type by remember(editingTransaction) {
        mutableStateOf(editingTransaction?.type ?: TransactionEntity.TYPE_EXPENSE)
    }
    var amountText by remember(editingTransaction) {
        mutableStateOf(
            if (editingTransaction != null) {
                String.format(
                    Locale.US,
                    "%.2f",
                    editingTransaction.amountInCents / 100.0
                )
            } else {
                ""
            }
        )
    }

    val activeCategories = if (type == TransactionEntity.TYPE_EXPENSE) expenseCategories else incomeCategories

    var selectedCategory by remember(editingTransaction) {
        mutableStateOf(
            editingTransaction?.category ?: expenseCategories.firstOrNull().orEmpty()
        )
    }
    var noteText by remember(editingTransaction) {
        mutableStateOf(editingTransaction?.note.orEmpty())
    }

    var pickedDate by remember(initialDateTime) { mutableStateOf(initialDateTime.toLocalDate()) }
    var pickedTime by remember(initialDateTime) { mutableStateOf(initialDateTime.toLocalTime()) }

    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showAddCategoryDialog by remember { mutableStateOf(false) }
    var quickCatInput by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val displayCategories = remember(activeCategories, selectedCategory) {
        if (selectedCategory.isNotBlank() && selectedCategory !in activeCategories) {
            listOf(selectedCategory) + activeCategories
        } else {
            activeCategories
        }
    }

    val evaluatedCents = remember(amountText) {
        AmountExpressionEvaluator.evaluateToCents(amountText)
    }
    val hasMathOperator = remember(amountText) {
        AmountExpressionEvaluator.containsOperator(amountText)
    }

    val accentColor = if (type == TransactionEntity.TYPE_EXPENSE) colors.expense else colors.income

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (editingTransaction == null) "记一笔" else "编辑账单",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                if (editingTransaction != null && onDelete != null) {
                    IconButton(onClick = { showDeleteConfirm = true }) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = "删除账单",
                            tint = colors.expense
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val isExpense = type == TransactionEntity.TYPE_EXPENSE
                FilterChip(
                    selected = isExpense,
                    onClick = {
                        if (!isExpense) {
                            type = TransactionEntity.TYPE_EXPENSE
                            selectedCategory = expenseCategories.firstOrNull().orEmpty()
                        }
                    },
                    label = {
                        Text(
                            text = "支出",
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = colors.expense,
                        selectedLabelColor = Color.White
                    ),
                    modifier = Modifier.weight(1f)
                )

                FilterChip(
                    selected = !isExpense,
                    onClick = {
                        if (isExpense) {
                            type = TransactionEntity.TYPE_INCOME
                            selectedCategory = incomeCategories.firstOrNull().orEmpty()
                        }
                    },
                    label = {
                        Text(
                            text = "收入",
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = colors.income,
                        selectedLabelColor = Color.White
                    ),
                    modifier = Modifier.weight(1f)
                )
            }

            // 金额框（内置简易计算器，支持 15+8.5 / 60÷3 等算式）
            OutlinedTextField(
                value = amountText,
                onValueChange = { raw ->
                    amountText = AmountExpressionEvaluator.sanitizeInput(raw)
                    errorMessage = null
                },
                label = { Text("金额（支持 15+8.5 算式计算）") },
                prefix = { Text("¥ ", fontWeight = FontWeight.Bold) },
                placeholder = { Text("0.00 或 12.5+6") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                modifier = Modifier.fillMaxWidth()
            )

            // 简易计算器运算符快捷按键栏
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val ops = listOf('+' to "+", '-' to "-", '×' to "×", '÷' to "÷")
                ops.forEach { (opChar, label) ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colors.metricTileBg,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                amountText = AmountExpressionEvaluator.appendOperator(amountText, opChar)
                            }
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.brandAccent.copy(alpha = 0.16f),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            val res = AmountExpressionEvaluator.evaluateToCents(amountText)
                            if (res != null) {
                                amountText = String.format(Locale.US, "%.2f", res / 100.0)
                            }
                        }
                ) {
                    Text(
                        text = "=",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.brandAccent,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.expenseSoftBg,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            amountText = ""
                            errorMessage = null
                        }
                ) {
                    Text(
                        text = "C",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.expense,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 9.dp)
                    )
                }
            }

            if (hasMathOperator) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.metricTileBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (evaluatedCents != null) {
                            "算式结果：${Formatters.formatCents(evaluatedCents)}（可直接保存或点 = 结算）"
                        } else {
                            "算式输入中，请补全数字…"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (evaluatedCents != null) colors.brandAccent else colors.textSecondary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { showDatePicker = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1.3f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.CalendarToday,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(Formatters.formatDate(pickedDate))
                }

                OutlinedButton(
                    onClick = { showTimePicker = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Schedule,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        String.format(
                            Locale.US,
                            "%02d:%02d",
                            pickedTime.hour,
                            pickedTime.minute
                        )
                    )
                }
            }

            Text(
                text = if (type == TransactionEntity.TYPE_EXPENSE) "支出原因" else "收入来源",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                displayCategories.forEach { catName ->
                    val selected = selectedCategory == catName
                    FilterChip(
                        selected = selected,
                        onClick = {
                            selectedCategory = catName
                            errorMessage = null
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Categories.iconFor(catName, type),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text(catName) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = accentColor.copy(alpha = 0.18f),
                            selectedLabelColor = accentColor,
                            selectedLeadingIconColor = accentColor
                        )
                    )
                }

                FilterChip(
                    selected = false,
                    onClick = {
                        quickCatInput = ""
                        showAddCategoryDialog = true
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text("新增分类") }
                )
            }

            OutlinedTextField(
                value = noteText,
                onValueChange = { if (it.length <= 60) noteText = it },
                label = { Text("备注（选填）") },
                placeholder = { Text("补充说明，例如：食堂午饭、买教材") },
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

            Button(
                onClick = {
                    val cents = evaluatedCents
                    when {
                        cents == null -> errorMessage = "请输入大于 0 的有效金额或完整算式"
                        selectedCategory.isBlank() -> errorMessage = "请选择一个原因分类"
                        else -> {
                            val ts = LocalDateTime.of(pickedDate, pickedTime)
                                .atZone(zone)
                                .toInstant()
                                .toEpochMilli()
                            onSave(
                                editingTransaction?.id ?: 0L,
                                type,
                                cents,
                                selectedCategory,
                                noteText,
                                ts
                            )
                        }
                    }
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = accentColor,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text(
                    text = if (editingTransaction == null) "保存账单" else "保存修改",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }

    if (showAddCategoryDialog) {
        AlertDialog(
            onDismissRequest = { showAddCategoryDialog = false },
            title = {
                Text(
                    text = if (type == TransactionEntity.TYPE_EXPENSE) "新增支出分类" else "新增收入分类",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                OutlinedTextField(
                    value = quickCatInput,
                    onValueChange = { if (it.length <= 16) quickCatInput = it },
                    label = { Text("分类名称") },
                    placeholder = { Text("例如：咖啡、宠物、房租") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val trimmed = quickCatInput.trim()
                        if (trimmed.isNotEmpty()) {
                            onQuickAddCategory(type, trimmed)
                            selectedCategory = trimmed
                            showAddCategoryDialog = false
                        }
                    }
                ) {
                    Text("添加并选中")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddCategoryDialog = false }) {
                    Text("取消")
                }
            }
        )
    }

    if (showDatePicker) {
        val initialUtcMillis = pickedDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialUtcMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            pickedDate = Instant.ofEpochMilli(millis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("确定")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("取消")
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showTimePicker) {
        val timeState = rememberTimePickerState(
            initialHour = pickedTime.hour,
            initialMinute = pickedTime.minute,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("选择记录时间") },
            text = { TimePicker(state = timeState) },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickedTime = LocalTime.of(timeState.hour, timeState.minute)
                        showTimePicker = false
                    }
                ) {
                    Text("确定")
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text("取消")
                }
            }
        )
    }

    if (showDeleteConfirm && editingTransaction != null && onDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("删除这笔账单？") },
            text = {
                Text("删除后将无法恢复：${editingTransaction.category} ${Formatters.formatCents(editingTransaction.amountInCents)}")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete(editingTransaction)
                    }
                ) {
                    Text("删除", color = colors.expense)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("取消")
                }
            }
        )
    }
}
