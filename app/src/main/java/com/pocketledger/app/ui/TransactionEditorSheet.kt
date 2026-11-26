package com.pocketledger.app.ui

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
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

    // 如果正在编辑的旧账单分类后来被删除了，仍临时显示出来以免丢失
    val displayCategories = remember(activeCategories, selectedCategory) {
        if (selectedCategory.isNotBlank() && selectedCategory !in activeCategories) {
            listOf(selectedCategory) + activeCategories
        } else {
            activeCategories
        }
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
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
                label = { Text("金额") },
                prefix = { Text("¥ ", fontWeight = FontWeight.Bold) },
                placeholder = { Text("0.00") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth()
            )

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
                    val cents = Formatters.parseYuanToCents(amountText)
                    when {
                        cents == null -> errorMessage = "请输入大于 0 的有效金额（最多两位小数）"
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
