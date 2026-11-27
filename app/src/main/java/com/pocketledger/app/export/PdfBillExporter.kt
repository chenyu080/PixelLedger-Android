package com.pocketledger.app.export

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.pocketledger.app.data.BillingPeriod
import com.pocketledger.app.data.BudgetAlertLevel
import com.pocketledger.app.data.BudgetSummary
import com.pocketledger.app.data.CategoryBudgetStatus
import com.pocketledger.app.data.CategoryTotal
import com.pocketledger.app.data.TransactionEntity
import com.pocketledger.app.ui.Formatters
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

data class BillExportReport(
    val title: String,
    val periodLabel: String,
    val suggestedFileName: String,
    val transactions: List<TransactionEntity>,
    val expenseByCategory: List<CategoryTotal> = emptyList(),
    val incomeByCategory: List<CategoryTotal> = emptyList(),
    val budgetSummary: BudgetSummary? = null,
    val categoryBudgetStatuses: List<CategoryBudgetStatus> = emptyList(),
    val showDateInRow: Boolean = true
) {
    companion object {
        fun forDaily(
            date: LocalDate,
            transactions: List<TransactionEntity>,
            expenseByCategory: List<CategoryTotal> = emptyList(),
            incomeByCategory: List<CategoryTotal> = emptyList(),
            budgetSummary: BudgetSummary?
        ): BillExportReport {
            val fileDate = date.format(DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.US))
            return BillExportReport(
                title = "像素记账 · 每日账单报表",
                periodLabel = Formatters.formatDate(date),
                suggestedFileName = "像素记账_日账单_$fileDate.pdf",
                transactions = transactions,
                expenseByCategory = expenseByCategory,
                incomeByCategory = incomeByCategory,
                budgetSummary = budgetSummary,
                showDateInRow = false
            )
        }

        fun forWeekly(
            weekStart: LocalDate,
            transactions: List<TransactionEntity>,
            expenseByCategory: List<CategoryTotal>,
            incomeByCategory: List<CategoryTotal>
        ): BillExportReport {
            val fileDate = weekStart.format(DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.US))
            return BillExportReport(
                title = "像素记账 · 每周账单报表",
                periodLabel = "${weekStart.year}年 ${Formatters.formatWeekRange(weekStart)}",
                suggestedFileName = "像素记账_周账单_$fileDate.pdf",
                transactions = transactions,
                expenseByCategory = expenseByCategory,
                incomeByCategory = incomeByCategory,
                budgetSummary = null,
                showDateInRow = true
            )
        }

        fun forMonthly(
            period: BillingPeriod,
            transactions: List<TransactionEntity>,
            expenseByCategory: List<CategoryTotal>,
            incomeByCategory: List<CategoryTotal>,
            budgetSummary: BudgetSummary,
            categoryBudgetStatuses: List<CategoryBudgetStatus>
        ): BillExportReport {
            val fileMonth = period.anchorMonth.format(DateTimeFormatter.ofPattern("yyyy-MM", Locale.US))
            val reportTitle = if (period.isCustomCycle) "像素记账 · 账期账单报表" else "像素记账 · 月度账单报表"
            val filePrefix = if (period.isCustomCycle) "像素记账_账期账单_" else "像素记账_月账单_"
            return BillExportReport(
                title = reportTitle,
                periodLabel = Formatters.formatPeriodWithRange(period),
                suggestedFileName = "$filePrefix$fileMonth.pdf",
                transactions = transactions,
                expenseByCategory = expenseByCategory,
                incomeByCategory = incomeByCategory,
                budgetSummary = budgetSummary,
                categoryBudgetStatuses = categoryBudgetStatuses,
                showDateInRow = true
            )
        }
    }
}

object PdfBillExporter {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_X = 36f
    private const val CONTENT_WIDTH = PAGE_WIDTH - MARGIN_X * 2
    private const val BOTTOM_LIMIT = PAGE_HEIGHT - 46f

    private val colorPrimary = Color.parseColor("#0F766E")
    private val colorPrimarySoft = Color.parseColor("#E6F4F1")
    private val colorTextDark = Color.parseColor("#0F172A")
    private val colorTextMuted = Color.parseColor("#64748B")
    private val colorDivider = Color.parseColor("#E2E8F0")
    private val colorRowAlt = Color.parseColor("#F8FAFC")
    private val colorExpense = Color.parseColor("#DC2626")
    private val colorIncome = Color.parseColor("#059669")
    private val colorWarningBg = Color.parseColor("#FEF3C7")
    private val colorWarningText = Color.parseColor("#B45309")
    private val colorDangerBg = Color.parseColor("#FEE2E2")

    fun exportToUri(context: Context, uri: Uri, report: BillExportReport) {
        val outputStream = context.contentResolver.openOutputStream(uri)
            ?: throw IllegalStateException("无法打开目标文件进行写入")
        outputStream.use { stream ->
            writePdf(report, stream)
        }
    }

    fun exportToShareUri(context: Context, report: BillExportReport): Uri {
        val exportDir = File(context.cacheDir, "exports")
        if (!exportDir.exists()) {
            exportDir.mkdirs()
        }
        val safeFile = File(exportDir, report.suggestedFileName)
        FileOutputStream(safeFile).use { stream ->
            writePdf(report, stream)
        }
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            safeFile
        )
    }

    private fun writePdf(report: BillExportReport, outputStream: OutputStream) {
        val document = PdfDocument()
        try {
            val renderer = PdfRenderer(document, report)
            renderer.render()
            document.writeTo(outputStream)
            outputStream.flush()
        } finally {
            document.close()
        }
    }

    private class PdfRenderer(
        private val document: PdfDocument,
        private val report: BillExportReport
    ) {
        private var pageNumber = 0
        private var currentPage: PdfDocument.Page? = null
        private var canvas: Canvas = Canvas()
        private var cursorY = 0f

        private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorDivider
            strokeWidth = 1f
        }
        private val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        private val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CCFBF1")
            textSize = 10.5f
        }
        private val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorPrimary
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorTextMuted
            textSize = 9.5f
        }
        private val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorTextDark
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        private val tableHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorTextDark
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        private val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorTextDark
            textSize = 9.5f
        }
        private val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorTextMuted
            textSize = 8.5f
        }

        fun render() {
            startNewPage(drawMainHeader = true)
            drawSummarySection()
            drawBudgetSection()
            if (report.categoryBudgetStatuses.isNotEmpty()) {
                drawCategoryBudgetSection()
            }
            if (report.expenseByCategory.isNotEmpty()) {
                drawCategoryBreakdown("支出原因统计", report.expenseByCategory, colorExpense)
            }
            if (report.incomeByCategory.isNotEmpty()) {
                drawCategoryBreakdown("收入来源统计", report.incomeByCategory, colorIncome)
            }
            drawTransactionTable()
            finishCurrentPage()
        }

        private fun startNewPage(drawMainHeader: Boolean) {
            finishCurrentPage()
            pageNumber += 1
            val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
            val page = document.startPage(pageInfo)
            currentPage = page
            canvas = page.canvas

            if (drawMainHeader) {
                fillPaint.color = colorPrimary
                canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 84f, fillPaint)
                canvas.drawText(report.title, MARGIN_X, 38f, titlePaint)
                val exportedAt = LocalDateTime.now()
                    .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", Locale.CHINA))
                canvas.drawText(
                    "账期：${report.periodLabel}    |    导出时间：$exportedAt",
                    MARGIN_X,
                    62f,
                    subtitlePaint
                )
                cursorY = 104f
            } else {
                canvas.drawText(
                    "${report.title}（${report.periodLabel}）",
                    MARGIN_X,
                    34f,
                    footerPaint
                )
                canvas.drawLine(MARGIN_X, 42f, PAGE_WIDTH - MARGIN_X, 42f, linePaint)
                cursorY = 58f
            }
        }

        private fun finishCurrentPage() {
            val page = currentPage ?: return
            canvas.drawLine(
                MARGIN_X,
                PAGE_HEIGHT - 34f,
                PAGE_WIDTH - MARGIN_X,
                PAGE_HEIGHT - 34f,
                linePaint
            )
            val footerLeft = "由 像素记账 App 本地导出"
            val footerRight = "第 $pageNumber 页"
            canvas.drawText(footerLeft, MARGIN_X, PAGE_HEIGHT - 18f, footerPaint)
            val rightWidth = footerPaint.measureText(footerRight)
            canvas.drawText(
                footerRight,
                PAGE_WIDTH - MARGIN_X - rightWidth,
                PAGE_HEIGHT - 18f,
                footerPaint
            )
            document.finishPage(page)
            currentPage = null
        }

        private fun ensureSpace(heightNeeded: Float, onNewPage: (() -> Unit)? = null) {
            if (cursorY + heightNeeded > BOTTOM_LIMIT) {
                startNewPage(drawMainHeader = false)
                onNewPage?.invoke()
            }
        }

        private fun drawSummarySection() {
            val totalExpense = report.transactions.filter { it.isExpense }.sumOf { it.amountInCents }
            val totalIncome = report.transactions.filter { !it.isExpense }.sumOf { it.amountInCents }
            val netBalance = totalIncome - totalExpense

            val cardRect = RectF(MARGIN_X, cursorY, PAGE_WIDTH - MARGIN_X, cursorY + 62f)
            fillPaint.color = colorPrimarySoft
            canvas.drawRoundRect(cardRect, 8f, 8f, fillPaint)

            val colWidth = CONTENT_WIDTH / 4f
            val metrics = listOf(
                Triple("总支出", Formatters.formatCents(totalExpense), colorExpense),
                Triple("总收入", Formatters.formatCents(totalIncome), colorIncome),
                Triple("结余", Formatters.formatCents(netBalance, showSign = true), colorTextDark),
                Triple("账单笔数", "${report.transactions.size} 笔", colorPrimary)
            )

            metrics.forEachIndexed { idx, (label, value, color) ->
                val x = MARGIN_X + idx * colWidth + 12f
                canvas.drawText(label, x, cursorY + 22f, labelPaint)
                valuePaint.color = color
                canvas.drawText(value, x, cursorY + 44f, valuePaint)
            }
            valuePaint.color = colorTextDark
            cursorY += 78f
        }

        private fun drawBudgetSection() {
            val budget = report.budgetSummary ?: return
            val periodName = Formatters.formatPeriodTitle(budget.period)
            val dailyUsedStr = Formatters.formatCents(budget.dailyAverageSpentInCents)
            val elapsedDesc = when {
                budget.isCurrentMonth -> "已过 ${budget.elapsedDays} 天"
                budget.isPastMonth -> "全期 ${budget.totalDaysInMonth} 天"
                else -> "尚未开始"
            }

            if (!budget.hasBudget) {
                if (!report.showDateInRow) return
                ensureSpace(40f)
                val boxRect = RectF(MARGIN_X, cursorY, PAGE_WIDTH - MARGIN_X, cursorY + 30f)
                fillPaint.color = colorRowAlt
                canvas.drawRoundRect(boxRect, 8f, 8f, fillPaint)
                bodyPaint.color = colorTextDark
                canvas.drawText(
                    "$periodName 日均使用额度：$dailyUsedStr（$elapsedDesc）    |    未设置账期预算",
                    MARGIN_X + 12f,
                    cursorY + 19f,
                    bodyPaint
                )
                cursorY += 44f
                return
            }

            ensureSpace(76f)
            val (bgColor, textColor, statusLabel) = when (budget.alertLevel) {
                BudgetAlertLevel.EXCEEDED -> Triple(
                    colorDangerBg,
                    colorExpense,
                    "已超支 ${Formatters.formatCents(-budget.remainingInCents)}"
                )
                BudgetAlertLevel.WARNING -> Triple(
                    colorWarningBg,
                    colorWarningText,
                    "已触发 ${budget.warningThresholdPercent}% 预警，剩余 ${Formatters.formatCents(budget.remainingInCents)}"
                )
                else -> Triple(
                    colorRowAlt,
                    colorPrimary,
                    "预算正常，剩余 ${Formatters.formatCents(budget.remainingInCents)}"
                )
            }

            val remainingDailyLabel = when {
                budget.isPastMonth -> "本期已结束"
                budget.remainingDailyAvailableInCents != null -> {
                    val dayTag = if (budget.isCurrentMonth) {
                        "含今日剩 ${budget.remainingDays} 天"
                    } else {
                        "全期 ${budget.remainingDays} 天"
                    }
                    "${Formatters.formatCents(budget.remainingDailyAvailableInCents!!)}/天（$dayTag）"
                }
                else -> "-"
            }

            val boxRect = RectF(MARGIN_X, cursorY, PAGE_WIDTH - MARGIN_X, cursorY + 64f)
            fillPaint.color = bgColor
            canvas.drawRoundRect(boxRect, 8f, 8f, fillPaint)

            val usageStr = String.format(Locale.US, "%.1f%%", budget.usagePercent)
            val titleText = "$periodName 账期预算：${Formatters.formatCents(budget.budgetInCents)}    已支出：${Formatters.formatCents(budget.spentInCents)}（$usageStr）"
            bodyPaint.color = colorTextDark
            bodyPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            canvas.drawText(titleText, MARGIN_X + 12f, cursorY + 19f, bodyPaint)

            bodyPaint.typeface = Typeface.DEFAULT
            bodyPaint.color = colorTextDark
            canvas.drawText(
                "日均使用额度：$dailyUsedStr/天（$elapsedDesc）    |    剩余日均可用：$remainingDailyLabel",
                MARGIN_X + 12f,
                cursorY + 37f,
                bodyPaint
            )

            bodyPaint.color = textColor
            canvas.drawText("预算状态：$statusLabel", MARGIN_X + 12f, cursorY + 54f, bodyPaint)
            bodyPaint.color = colorTextDark

            cursorY += 80f
        }

        private fun drawCategoryBudgetSection() {
            ensureSpace(44f)
            canvas.drawText("分类独立预算执行情况", MARGIN_X, cursorY + 12f, sectionPaint)
            cursorY += 22f

            report.categoryBudgetStatuses.forEach { st ->
                ensureSpace(22f)
                val accent = when (st.alertLevel) {
                    BudgetAlertLevel.EXCEEDED -> colorExpense
                    BudgetAlertLevel.WARNING -> colorWarningText
                    else -> colorPrimary
                }
                val ratio = st.usageRatio.coerceIn(0f, 1f)
                val pct = String.format(Locale.US, "%.0f%%", st.usagePercent)

                bodyPaint.color = colorTextDark
                canvas.drawText(ellipsize(st.category, bodyPaint, 95f), MARGIN_X + 4f, cursorY + 13f, bodyPaint)

                val barLeft = MARGIN_X + 106f
                val barWidth = 175f
                val barTop = cursorY + 5f
                val barBottom = cursorY + 13f
                fillPaint.color = colorDivider
                canvas.drawRoundRect(RectF(barLeft, barTop, barLeft + barWidth, barBottom), 4f, 4f, fillPaint)
                fillPaint.color = accent
                canvas.drawRoundRect(
                    RectF(barLeft, barTop, barLeft + barWidth * ratio, barBottom),
                    4f,
                    4f,
                    fillPaint
                )

                val detail = "${Formatters.formatCents(st.spentInCents)} / ${Formatters.formatCents(st.budgetInCents)} ($pct)"
                bodyPaint.color = accent
                val w = bodyPaint.measureText(detail)
                canvas.drawText(detail, PAGE_WIDTH - MARGIN_X - w, cursorY + 13f, bodyPaint)

                cursorY += 20f
            }
            bodyPaint.color = colorTextDark
            cursorY += 12f
        }

        private fun drawCategoryBreakdown(
            sectionTitle: String,
            categories: List<CategoryTotal>,
            accentColor: Int
        ) {
            val total = categories.sumOf { it.totalCents }.coerceAtLeast(1L)
            ensureSpace(44f)
            canvas.drawText(sectionTitle, MARGIN_X, cursorY + 12f, sectionPaint)
            cursorY += 22f

            categories.forEach { item ->
                ensureSpace(22f)
                val ratio = (item.totalCents.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                val pct = String.format(Locale.US, "%.1f%%", ratio * 100f)

                bodyPaint.color = colorTextDark
                canvas.drawText(ellipsize(item.category, bodyPaint, 110f), MARGIN_X + 4f, cursorY + 13f, bodyPaint)

                val barLeft = MARGIN_X + 125f
                val barWidth = 220f
                val barTop = cursorY + 5f
                val barBottom = cursorY + 13f
                fillPaint.color = colorDivider
                canvas.drawRoundRect(RectF(barLeft, barTop, barLeft + barWidth, barBottom), 4f, 4f, fillPaint)
                fillPaint.color = accentColor
                canvas.drawRoundRect(
                    RectF(barLeft, barTop, barLeft + barWidth * ratio, barBottom),
                    4f,
                    4f,
                    fillPaint
                )

                val pctWidth = labelPaint.measureText(pct)
                canvas.drawText(pct, barLeft + barWidth + 46f - pctWidth, cursorY + 13f, labelPaint)

                val amtText = Formatters.formatCents(item.totalCents)
                bodyPaint.color = accentColor
                val amtWidth = bodyPaint.measureText(amtText)
                canvas.drawText(amtText, PAGE_WIDTH - MARGIN_X - amtWidth, cursorY + 13f, bodyPaint)

                cursorY += 20f
            }

            bodyPaint.color = colorTextDark
            cursorY += 12f
        }

        private fun drawTransactionTable() {
            ensureSpace(50f)
            canvas.drawText("账单明细", MARGIN_X, cursorY + 12f, sectionPaint)
            cursorY += 22f

            if (report.transactions.isEmpty()) {
                canvas.drawText("该账期内暂无账单记录。", MARGIN_X + 4f, cursorY + 16f, labelPaint)
                cursorY += 28f
                return
            }

            drawTableHeader()

            report.transactions.forEachIndexed { index, tx ->
                ensureSpace(24f) {
                    drawTableHeader()
                }

                if (index % 2 == 1) {
                    fillPaint.color = colorRowAlt
                    canvas.drawRect(MARGIN_X, cursorY, PAGE_WIDTH - MARGIN_X, cursorY + 22f, fillPaint)
                }

                val textY = cursorY + 15f
                val timeStr = if (report.showDateInRow) {
                    Formatters.formatDateTime(tx.timestamp)
                } else {
                    Formatters.formatTime(tx.timestamp)
                }

                bodyPaint.color = colorTextMuted
                canvas.drawText(timeStr, MARGIN_X + 6f, textY, bodyPaint)

                val typeLabel = if (tx.isExpense) "支出" else "收入"
                bodyPaint.color = if (tx.isExpense) colorExpense else colorIncome
                canvas.drawText(typeLabel, MARGIN_X + 114f, textY, bodyPaint)

                bodyPaint.color = colorTextDark
                canvas.drawText(
                    ellipsize(tx.category, bodyPaint, 84f),
                    MARGIN_X + 156f,
                    textY,
                    bodyPaint
                )

                bodyPaint.color = colorTextMuted
                val noteDisplay = if (tx.note.isBlank()) "-" else tx.note
                canvas.drawText(
                    ellipsize(noteDisplay, bodyPaint, 175f),
                    MARGIN_X + 246f,
                    textY,
                    bodyPaint
                )

                val amountStr = if (tx.isExpense) {
                    "-${Formatters.formatCents(tx.amountInCents)}"
                } else {
                    "+${Formatters.formatCents(tx.amountInCents)}"
                }
                bodyPaint.color = if (tx.isExpense) colorExpense else colorIncome
                bodyPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                val amtWidth = bodyPaint.measureText(amountStr)
                canvas.drawText(amountStr, PAGE_WIDTH - MARGIN_X - 6f - amtWidth, textY, bodyPaint)
                bodyPaint.typeface = Typeface.DEFAULT

                canvas.drawLine(MARGIN_X, cursorY + 22f, PAGE_WIDTH - MARGIN_X, cursorY + 22f, linePaint)
                cursorY += 22f
            }
            bodyPaint.color = colorTextDark
        }

        private fun drawTableHeader() {
            fillPaint.color = colorPrimarySoft
            canvas.drawRect(MARGIN_X, cursorY, PAGE_WIDTH - MARGIN_X, cursorY + 24f, fillPaint)
            val textY = cursorY + 16f
            canvas.drawText(if (report.showDateInRow) "记录时间" else "时间", MARGIN_X + 6f, textY, tableHeaderPaint)
            canvas.drawText("类型", MARGIN_X + 114f, textY, tableHeaderPaint)
            canvas.drawText("原因分类", MARGIN_X + 156f, textY, tableHeaderPaint)
            canvas.drawText("备注", MARGIN_X + 246f, textY, tableHeaderPaint)
            val amountHeader = "金额"
            val headerW = tableHeaderPaint.measureText(amountHeader)
            canvas.drawText(amountHeader, PAGE_WIDTH - MARGIN_X - 6f - headerW, textY, tableHeaderPaint)
            cursorY += 24f
        }

        private fun ellipsize(text: String, paint: Paint, maxWidth: Float): String {
            if (paint.measureText(text) <= maxWidth) return text
            val ellipsis = "…"
            var end = text.length
            while (end > 1 && paint.measureText(text.substring(0, end) + ellipsis) > maxWidth) {
                end--
            }
            return text.substring(0, end) + ellipsis
        }
    }
}
