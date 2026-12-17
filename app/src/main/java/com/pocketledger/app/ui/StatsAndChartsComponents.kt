package com.pocketledger.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pocketledger.app.data.CategoryTotal
import com.pocketledger.app.data.TransactionEntity
import com.pocketledger.app.ui.theme.LocalLedgerColors
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.Locale

data class DailyTrendPoint(
    val date: LocalDate,
    val amountCents: Long
)

@Composable
fun SpendingTrendChartCard(
    title: String,
    startDate: LocalDate,
    endDateInclusive: LocalDate,
    transactions: List<TransactionEntity>,
    elapsedDaysForAverage: Int? = null,
    dailyBudgetReferenceCents: Long? = null,
    defaultLineMode: Boolean = false
) {
    val colors = LocalLedgerColors.current
    val s = LocalAppStrings.current
    var showExpense by remember { mutableStateOf(true) }
    var useLineChart by remember { mutableStateOf(defaultLineMode) }

    val totalDays = remember(startDate, endDateInclusive) {
        (ChronoUnit.DAYS.between(startDate, endDateInclusive).toInt() + 1).coerceAtLeast(1)
    }

    val points = remember(startDate, totalDays, transactions, showExpense) {
        val zone = ZoneId.systemDefault()
        val sumByDate = mutableMapOf<LocalDate, Long>()
        transactions.forEach { tx ->
            if (tx.isExpense == showExpense) {
                val d = Instant.ofEpochMilli(tx.timestamp).atZone(zone).toLocalDate()
                sumByDate[d] = (sumByDate[d] ?: 0L) + tx.amountInCents
            }
        }
        (0 until totalDays).map { offset ->
            val d = startDate.plusDays(offset.toLong())
            DailyTrendPoint(date = d, amountCents = sumByDate[d] ?: 0L)
        }
    }

    var selectedIndex by remember(startDate, endDateInclusive, showExpense, transactions.size) {
        val peakIdx = points.indices.maxByOrNull { points[it].amountCents }
            ?.takeIf { points[it].amountCents > 0L } ?: -1
        mutableIntStateOf(peakIdx)
    }

    val totalCents = remember(points) { points.sumOf { it.amountCents } }
    val activeDayCount = remember(points) { points.count { it.amountCents > 0L } }
    val peakPoint = remember(points) { points.maxByOrNull { it.amountCents } }
    val avgDivisor = (elapsedDaysForAverage ?: totalDays).coerceIn(1, totalDays)
    val avgDailyCents = if (totalCents > 0L) {
        (totalCents + avgDivisor / 2L) / avgDivisor.toLong()
    } else {
        0L
    }

    val accentColor = if (showExpense) colors.expense else colors.income
    val gridColor = MaterialTheme.colorScheme.surfaceVariant
    val budgetRefLineColor = colors.warning
    val avgRefLineColor = colors.brandAccent

    val showBudgetLine = showExpense && dailyBudgetReferenceCents != null && dailyBudgetReferenceCents > 0L
    val maxChartValue = remember(points, avgDailyCents, showBudgetLine, dailyBudgetReferenceCents) {
        val dataMax = points.maxOfOrNull { it.amountCents } ?: 0L
        val refMax = if (showBudgetLine) dailyBudgetReferenceCents ?: 0L else 0L
        maxOf(dataMax, avgDailyCents, refMax, 100L)
    }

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
            // 顶部标题与切换按钮
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = !useLineChart,
                        onClick = { useLineChart = false },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.BarChart,
                                contentDescription = s.barChartDesc,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text(s.barChart) }
                    )
                    FilterChip(
                        selected = useLineChart,
                        onClick = { useLineChart = true },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.ShowChart,
                                contentDescription = s.lineChartDesc,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text(s.lineChart) }
                    )
                }
            }

            // 支出 / 收入切换 + 图例
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = showExpense,
                        onClick = { showExpense = true },
                        label = { Text(s.expenseTrend) }
                    )
                    FilterChip(
                        selected = !showExpense,
                        onClick = { showExpense = false },
                        label = { Text(s.incomeTrend) }
                    )
                }

                if (totalCents > 0L) {
                    Text(
                        text = s.peakLabel(Formatters.formatCents(peakPoint?.amountCents ?: 0L)),
                        style = MaterialTheme.typography.labelSmall,
                        color = accentColor,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            if (totalCents == 0L) {
                Text(
                    text = if (showExpense) s.noExpenseInPeriod else s.noIncomeInPeriod,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(vertical = 18.dp)
                )
            } else {
                // 选中日期详情条（点击图表任意位置可切换）
                val activePoint = points.getOrNull(selectedIndex)
                if (activePoint != null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colors.metricTileBg,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = s.chartTapHint(Formatters.formatShortDateWithWeekday(activePoint.date)),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary
                            )
                            Text(
                                text = Formatters.formatCents(activePoint.amountCents),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = accentColor
                            )
                        }
                    }
                }

                // 原生 Canvas 趋势图（支持点击选中日期）
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(168.dp)
                        .pointerInput(points) {
                            detectTapGestures { offset ->
                                if (points.isNotEmpty() && size.width > 0) {
                                    val idx = ((offset.x / size.width) * points.size)
                                        .toInt()
                                        .coerceIn(0, points.lastIndex)
                                    selectedIndex = idx
                                }
                            }
                        }
                ) {
                    val chartTop = 10.dp.toPx()
                    val chartBottom = size.height - 8.dp.toPx()
                    val chartHeight = (chartBottom - chartTop).coerceAtLeast(1f)
                    val n = points.size
                    val slotWidth = size.width / n.toFloat()

                    // 3 条浅色水平网格线
                    for (step in 0..2) {
                        val y = chartTop + chartHeight * (step / 2f)
                        drawLine(
                            color = gridColor,
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1.dp.toPx()
                        )
                    }

                    // 日均参考虚线
                    if (avgDailyCents > 0L) {
                        val avgY = chartBottom - (avgDailyCents.toFloat() / maxChartValue.toFloat()) * chartHeight
                        drawLine(
                            color = avgRefLineColor.copy(alpha = 0.7f),
                            start = Offset(0f, avgY),
                            end = Offset(size.width, avgY),
                            strokeWidth = 1.2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                        )
                    }

                    // 计划日均预算虚线（若设了预算）
                    if (showBudgetLine && dailyBudgetReferenceCents != null) {
                        val budgetY = chartBottom -
                            (dailyBudgetReferenceCents.toFloat() / maxChartValue.toFloat()) * chartHeight
                        drawLine(
                            color = budgetRefLineColor.copy(alpha = 0.75f),
                            start = Offset(0f, budgetY),
                            end = Offset(size.width, budgetY),
                            strokeWidth = 1.2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                        )
                    }

                    if (!useLineChart) {
                        // 柱状图模式
                        val barWidth = (slotWidth * 0.62f).coerceIn(3.dp.toPx(), 24.dp.toPx())
                        points.forEachIndexed { idx, pt ->
                            val ratio = (pt.amountCents.toFloat() / maxChartValue.toFloat()).coerceIn(0f, 1f)
                            val barH = if (pt.amountCents > 0L) {
                                (ratio * chartHeight).coerceAtLeast(3.dp.toPx())
                            } else {
                                0f
                            }
                            val centerX = slotWidth * (idx + 0.5f)
                            val left = centerX - barWidth / 2f
                            val isSelected = idx == selectedIndex

                            if (isSelected) {
                                drawRect(
                                    color = accentColor.copy(alpha = 0.08f),
                                    topLeft = Offset(slotWidth * idx, chartTop),
                                    size = Size(slotWidth, chartHeight)
                                )
                            }

                            if (barH > 0f) {
                                drawRoundRect(
                                    color = if (isSelected) accentColor else accentColor.copy(alpha = 0.58f),
                                    topLeft = Offset(left, chartBottom - barH),
                                    size = Size(barWidth, barH),
                                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                                )
                            }
                        }
                    } else {
                        // 折线图模式（带渐变填充 + 数据点）
                        val coords = points.mapIndexed { idx, pt ->
                            val ratio = (pt.amountCents.toFloat() / maxChartValue.toFloat()).coerceIn(0f, 1f)
                            val x = slotWidth * (idx + 0.5f)
                            val y = chartBottom - ratio * chartHeight
                            Offset(x, y)
                        }

                        if (coords.size >= 2) {
                            val linePath = Path().apply {
                                moveTo(coords.first().x, coords.first().y)
                                for (i in 1 until coords.size) {
                                    lineTo(coords[i].x, coords[i].y)
                                }
                            }
                            val fillPath = Path().apply {
                                moveTo(coords.first().x, chartBottom)
                                coords.forEach { lineTo(it.x, it.y) }
                                lineTo(coords.last().x, chartBottom)
                                close()
                            }
                            drawPath(
                                path = fillPath,
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        accentColor.copy(alpha = 0.24f),
                                        accentColor.copy(alpha = 0.02f)
                                    ),
                                    startY = chartTop,
                                    endY = chartBottom
                                )
                            )
                            drawPath(
                                path = linePath,
                                color = accentColor,
                                style = Stroke(
                                    width = 2.2.dp.toPx(),
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                            )
                        }

                        coords.forEachIndexed { idx, offset ->
                            val isSelected = idx == selectedIndex
                            if (isSelected) {
                                drawLine(
                                    color = accentColor.copy(alpha = 0.35f),
                                    start = Offset(offset.x, chartTop),
                                    end = Offset(offset.x, chartBottom),
                                    strokeWidth = 1.dp.toPx()
                                )
                                drawCircle(
                                    color = accentColor,
                                    radius = 5.dp.toPx(),
                                    center = offset
                                )
                                drawCircle(
                                    color = Color.White,
                                    radius = 2.dp.toPx(),
                                    center = offset
                                )
                            } else if (points[idx].amountCents > 0L) {
                                drawCircle(
                                    color = accentColor,
                                    radius = 2.6.dp.toPx(),
                                    center = offset
                                )
                            }
                        }
                    }
                }

                // X 轴日期刻度（周视图显示周一~周日，月/账期视图显示起/中/止）
                if (points.size == 7) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        points.forEachIndexed { idx, pt ->
                            Text(
                                text = Formatters.formatWeekdayShort(pt.date),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (idx == selectedIndex) FontWeight.Bold else FontWeight.Normal,
                                color = if (idx == selectedIndex) accentColor else colors.textSecondary
                            )
                        }
                    }
                } else if (points.size >= 3) {
                    val midPoint = points[points.size / 2]
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = Formatters.formatShortDate(points.first().date),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary
                        )
                        Text(
                            text = Formatters.formatShortDate(midPoint.date),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary
                        )
                        Text(
                            text = Formatters.formatShortDate(points.last().date),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary
                        )
                    }
                }

                // 底部统计摘要行（日均 / 最高单日 / 活跃天数）
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TrendMiniStat(
                        label = s.dailyAvgStatLabel(showExpense),
                        value = Formatters.formatCents(avgDailyCents),
                        accent = avgRefLineColor,
                        bgColor = colors.metricTileBg,
                        modifier = Modifier.weight(1f)
                    )
                    TrendMiniStat(
                        label = s.highestDayLabel,
                        value = if (peakPoint != null && peakPoint.amountCents > 0L) {
                            Formatters.formatShortDate(peakPoint.date)
                        } else {
                            "-"
                        },
                        accent = accentColor,
                        bgColor = colors.metricTileBg,
                        modifier = Modifier.weight(1f)
                    )
                    TrendMiniStat(
                        label = s.activeDaysLabel,
                        value = s.activeDaysValue(activeDayCount, totalDays),
                        accent = MaterialTheme.colorScheme.onSurface,
                        bgColor = colors.metricTileBg,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (showBudgetLine && dailyBudgetReferenceCents != null) {
                    Text(
                        text = s.dashedLegend(Formatters.formatCents(dailyBudgetReferenceCents)),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun TrendMiniStat(
    label: String,
    value: String,
    accent: Color,
    bgColor: Color,
    modifier: Modifier = Modifier
) {
    val colors = LocalLedgerColors.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = bgColor,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = accent
            )
        }
    }
}

@Composable
fun CategoryTotalsCard(
    title: String,
    expenseByCategory: List<CategoryTotal>,
    incomeByCategory: List<CategoryTotal>,
    selectedFilterCategory: String?,
    onToggleFilterCategory: (String?) -> Unit
) {
    val colors = LocalLedgerColors.current
    val s = LocalAppStrings.current
    var showExpenseStats by remember { mutableStateOf(true) }

    val activeCategories = if (showExpenseStats) expenseByCategory else incomeByCategory
    val activeTotal = remember(activeCategories) { activeCategories.sumOf { it.totalCents } }
    val activeType = if (showExpenseStats) TransactionEntity.TYPE_EXPENSE else TransactionEntity.TYPE_INCOME
    val activeColor = if (showExpenseStats) colors.expense else colors.income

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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (activeCategories.isNotEmpty()) {
                        Text(
                            text = s.categoryStatsSubtitle(activeCategories.size, Formatters.formatCents(activeTotal)),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = showExpenseStats,
                        onClick = {
                            showExpenseStats = true
                            onToggleFilterCategory(null)
                        },
                        label = { Text(s.expense) }
                    )
                    FilterChip(
                        selected = !showExpenseStats,
                        onClick = {
                            showExpenseStats = false
                            onToggleFilterCategory(null)
                        },
                        label = { Text(s.income) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (activeCategories.isEmpty() || activeTotal == 0L) {
                Text(
                    text = if (showExpenseStats) s.noExpenseStats else s.noIncomeStats,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(vertical = 10.dp)
                )
            } else {
                activeCategories.forEachIndexed { index, item ->
                    val ratio = (item.totalCents.toFloat() / activeTotal.toFloat()).coerceIn(0f, 1f)
                    val percentText = String.format(Locale.US, "%.1f%%", ratio * 100f)
                    val isSelected = selectedFilterCategory == item.category

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) activeColor.copy(alpha = 0.10f) else Color.Transparent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                onToggleFilterCategory(if (isSelected) null else item.category)
                            }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 6.dp)
                        ) {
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
                                    text = s.categoryWithCount(item.category, item.count),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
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
                                    fontWeight = FontWeight.Bold,
                                    color = activeColor
                                )
                            }

                            Spacer(modifier = Modifier.height(5.dp))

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
                    }

                    if (index < activeCategories.lastIndex) {
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                }
            }
        }
    }
}
