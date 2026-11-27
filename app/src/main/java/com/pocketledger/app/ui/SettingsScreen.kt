package com.pocketledger.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.SettingsBrightness
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pocketledger.app.data.BillingCycleConfig
import com.pocketledger.app.data.BillingPeriod
import com.pocketledger.app.data.RecurringBill
import com.pocketledger.app.data.ThemeMode
import com.pocketledger.app.data.TransactionEntity
import com.pocketledger.app.ui.theme.LocalLedgerColors
import java.time.LocalDate

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    themeMode: ThemeMode,
    billingCycleConfig: BillingCycleConfig,
    recurringBills: List<RecurringBill>,
    expenseCategories: List<String>,
    incomeCategories: List<String>,
    totalTransactionCount: Int,
    onThemeModeChange: (ThemeMode) -> Unit,
    onBillingCycleClick: () -> Unit,
    onRecurringBillsClick: () -> Unit,
    onAddCategory: (type: String, name: String) -> Boolean,
    onRemoveCategory: (type: String, name: String) -> Boolean,
    onResetCategories: (type: String) -> Unit,
    onExportJsonBackup: () -> Unit,
    onImportJsonBackupMerge: () -> Unit,
    onImportJsonBackupReplace: () -> Unit,
    onExportCsv: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val colors = LocalLedgerColors.current

    var managingExpense by remember { mutableStateOf(true) }
    var newCategoryName by remember { mutableStateOf("") }
    var showRestoreModeDialog by remember { mutableStateOf(false) }
    var showResetCatConfirm by remember { mutableStateOf(false) }

    val activeType = if (managingExpense) TransactionEntity.TYPE_EXPENSE else TransactionEntity.TYPE_INCOME
    val activeList = if (managingExpense) expenseCategories else incomeCategories

    val currentPeriod = remember(billingCycleConfig) {
        BillingPeriod.containing(LocalDate.now(), billingCycleConfig.effectiveStartDay)
    }
    val activeRecurringCount = remember(recurringBills) {
        recurringBills.count { it.enabled }
    }
    val nextRecurringDate = remember(recurringBills) {
        recurringBills.filter { it.enabled }.minByOrNull { it.nextDueDateEpochDay }?.nextDueDate
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. 周期性固定账单
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onRecurringBillsClick)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.EventRepeat,
                                contentDescription = null,
                                tint = colors.brandAccent,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "周期性固定账单",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(50),
                            color = colors.brandAccent.copy(alpha = 0.14f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Tune,
                                    contentDescription = null,
                                    tint = colors.brandAccent,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "管理 (${recurringBills.size})",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.brandAccent
                                )
                            }
                        }
                    }

                    Text(
                        text = if (activeRecurringCount == 0) {
                            "尚未启用周期账单，可设置房租、话费、会员订阅或每月固定生活费。"
                        } else {
                            val nextStr = nextRecurringDate?.let { Formatters.formatDate(it) } ?: "-"
                            "已启用 $activeRecurringCount 项周期规则 · 最近到期：$nextStr"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
            }
        }

        // 2. 账期计算模式（固定每月1日开始 vs 自定义起始日）
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onBillingCycleClick)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.DateRange,
                                contentDescription = null,
                                tint = colors.brandAccent,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "账期计算模式",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(50),
                            color = colors.brandAccent.copy(alpha = 0.14f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Tune,
                                    contentDescription = null,
                                    tint = colors.brandAccent,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "切换模式",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.brandAccent
                                )
                            }
                        }
                    }

                    Text(
                        text = if (billingCycleConfig.isCustomCycle) {
                            "当前模式：自定义账期（每月 ${billingCycleConfig.effectiveStartDay} 日开始）"
                        } else {
                            "当前模式：自然月（固定每月 1 日开始）"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )

                    Text(
                        text = "本账期范围：${Formatters.formatPeriodRange(currentPeriod)}（共 ${currentPeriod.totalDays} 天）",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
            }
        }

        // 3. 深色模式设置
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "外观与深色模式",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ThemeMode.entries.forEach { mode ->
                            val icon = when (mode) {
                                ThemeMode.SYSTEM -> Icons.Filled.SettingsBrightness
                                ThemeMode.LIGHT -> Icons.Filled.LightMode
                                ThemeMode.DARK -> Icons.Filled.DarkMode
                            }
                            FilterChip(
                                selected = themeMode == mode,
                                onClick = { onThemeModeChange(mode) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text(mode.label) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // 4. 自定义添加与删除消费/收入分类
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "消费与收入分类管理",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        TextButton(onClick = { showResetCatConfirm = true }) {
                            Icon(
                                imageVector = Icons.Filled.RestartAlt,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("恢复默认")
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = managingExpense,
                            onClick = { managingExpense = true },
                            label = { Text("支出分类 (${expenseCategories.size})") }
                        )
                        FilterChip(
                            selected = !managingExpense,
                            onClick = { managingExpense = false },
                            label = { Text("收入分类 (${incomeCategories.size})") }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = newCategoryName,
                            onValueChange = { if (it.length <= 16) newCategoryName = it },
                            placeholder = { Text(if (managingExpense) "添加新支出分类，如：咖啡、宠物" else "添加新收入分类，如：奖金") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                val trimmed = newCategoryName.trim()
                                if (trimmed.isEmpty()) {
                                    onShowMessage("请先输入分类名称")
                                } else {
                                    val added = onAddCategory(activeType, trimmed)
                                    if (added) {
                                        newCategoryName = ""
                                        onShowMessage("已添加分类「$trimmed」")
                                    } else {
                                        onShowMessage("该分类已存在")
                                    }
                                }
                            },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "添加",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("添加")
                        }
                    }

                    Text(
                        text = "点击分类右侧 × 可移除（至少保留 1 个，不影响已记历史账单）",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        activeList.forEach { cat ->
                            InputChip(
                                selected = false,
                                onClick = {},
                                leadingIcon = {
                                    Icon(
                                        imageVector = Categories.iconFor(cat, activeType),
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text(cat) },
                                trailingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "删除 $cat",
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clickable {
                                                if (activeList.size <= 1) {
                                                    onShowMessage("至少需要保留 1 个分类")
                                                } else {
                                                    val ok = onRemoveCategory(activeType, cat)
                                                    if (ok) onShowMessage("已移除分类「$cat」")
                                                }
                                            }
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }

        // 5. 数据备份与恢复
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "数据备份与恢复",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "当前本地共保存 $totalTransactionCount 笔账单。JSON 备份包含全部账单、周期账单、账期模式、自定义分类与预算设置。",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )

                    Button(
                        onClick = onExportJsonBackup,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Backup,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("导出完整备份（JSON）")
                    }

                    OutlinedButton(
                        onClick = { showRestoreModeDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Restore,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("从 JSON 备份恢复数据")
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)

                    OutlinedButton(
                        onClick = onExportCsv,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Filled.TableChart,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("导出全部账单为 CSV（Excel 表格）")
                    }
                }
            }
        }

        // 6. 安卓桌面小组件使用提示
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Filled.Widgets,
                        contentDescription = null,
                        tint = colors.brandAccent,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "安卓桌面小组件已就绪",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "长按手机主屏幕空白处 → 点击「微件 / 小组件」→ 找到「像素记账」，即可在桌面实时查看本账期剩余日均可用额度，并点击「+ 记一笔」秒速记账。",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                }
            }
        }
    }

    if (showRestoreModeDialog) {
        AlertDialog(
            onDismissRequest = { showRestoreModeDialog = false },
            title = { Text("选择数据恢复方式", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "• 合并导入：保留手机上现有账单，追加备份中的新记录（自动跳过重复项）。",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "• 覆盖恢复：清空当前所有账单与预算设置，完全还原为备份文件内容。",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.expense
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showRestoreModeDialog = false
                        onImportJsonBackupMerge()
                    }
                ) {
                    Text("合并导入（推荐）", fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                Row {
                    TextButton(
                        onClick = {
                            showRestoreModeDialog = false
                            onImportJsonBackupReplace()
                        }
                    ) {
                        Text("覆盖恢复", color = colors.expense)
                    }
                    TextButton(onClick = { showRestoreModeDialog = false }) {
                        Text("取消")
                    }
                }
            }
        )
    }

    if (showResetCatConfirm) {
        AlertDialog(
            onDismissRequest = { showResetCatConfirm = false },
            title = { Text("恢复默认分类？") },
            text = {
                Text("将把当前${if (managingExpense) "支出" else "收入"}分类列表重置为内置默认分类，已记录的历史账单不受影响。")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetCatConfirm = false
                        onResetCategories(activeType)
                        onShowMessage("已恢复默认分类")
                    }
                ) {
                    Text("确认恢复")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetCatConfirm = false }) {
                    Text("取消")
                }
            }
        )
    }
}
