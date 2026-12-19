package com.pocketledger.app.ocr

import com.pocketledger.app.data.CategoryPreferences
import com.pocketledger.app.data.TransactionEntity
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToLong

data class ParsedPageResult(
    val source: BillSource,
    val items: List<RecognizedBillItem>
)

/**
 * Pure-Kotlin coordinate-aware parser for Alipay and WeChat Pay bill screenshots.
 * Keeps original expenses and subsequent refund credits as separate normal expense/income items
 * without subtracting partial-refund subtext tags.
 */
object BillOcrParser {

    private val amountLineRegex = Regex("""^([+-])?\s*[¥￥]?\s*(\d{1,3}(?:,\d{3})*|\d+)(\.\d{1,2})?$""")
    private val partialRefundTagRegex = Regex(
        """(?:已部分退款|部分退款|已退款|已退|退款)\s*[\(\[\{]?\s*(?:[¥￥Yy羊元:：${'$'}]\s*)?(\d{1,3}(?:,\d{3})*(?:\.\d{1,2})?|\d+(?:\.\d{1,2})?)\s*元?\s*[\)\]\}]?"""
    )
    private val yearMonthHeaderRegex = Regex("""^(\d{4})\s*[年/-]\s*(\d{1,2})\s*月?$""")
    private val shortMonthHeaderRegex = Regex("""^(\d{1,2})\s*月$""")

    private val fullDateTimeRegex = Regex(
        """(\d{4})\s*[-/.年]\s*(\d{1,2})\s*[-/.月]\s*(\d{1,2})\s*(?:日\s*|\s+)(\d{1,2})[:;](\d{2})(?:[:;](\d{2}))?"""
    )
    private val monthDayTimeRegex = Regex(
        """(\d{1,2})\s*[月/-]\s*(\d{1,2})\s*(?:日\s*|\s+)(\d{1,2})[:;](\d{2})(?:[:;](\d{2}))?"""
    )
    private val relativeDateTimeRegex = Regex(
        """(今天|昨天|前天)\s*(\d{1,2})[:;](\d{2})(?:[:;](\d{2}))?"""
    )
    private val clockOnlyRegex = Regex("""^\d{1,2}:\d{2}(?::\d{2})?$""")

    private val alipayCategoryTags = setOf(
        "餐饮美食", "交通出行", "服饰装扮", "日用百货", "生活服务",
        "文教娱乐", "医疗健康", "住房物业", "运动户外", "数码电器",
        "爱车养车", "母婴亲子", "宠物用品", "转账红包", "充值提现",
        "投资理财", "保险保障", "信用借还", "公益捐赠", "其他", "其他消费"
    )

    private val detailTimeLabels = listOf("支付时间", "付款时间", "创建时间", "交易时间", "转账时间", "收款时间")

    private val navChromeKeywords = setOf(
        "账单", "全部账单", "筛选", "搜索", "统计", "收支分析", "月账单", "常见问题", "下载账单"
    )

    private val incomeDescriptionCues = listOf(
        "收款", "收到转账", "转账-来自", "红包-来自", "微信红包-来自", "收钱",
        "退款", "退回", "理赔", "赔付", "返现", "工资", "奖金", "薪资", "分红", "报销"
    )

    private val expenseOverrideCues = listOf(
        "转账-转给", "转给", "扫码付款", "扫二维码付款", "付款给", "支付给"
    )

    fun parseOcrLines(
        lines: List<OcrLine>,
        imageWidth: Int,
        imageHeight: Int,
        fallbackDate: LocalDate = LocalDate.now(),
        expenseCategories: List<String> = CategoryPreferences.DEFAULT_EXPENSE_CATEGORIES,
        incomeCategories: List<String> = CategoryPreferences.DEFAULT_INCOME_CATEGORIES,
        filterConfig: BillFilterConfig = BillFilterConfig(),
        sourceImageIndex: Int = 0,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): ParsedPageResult {
        if (lines.isEmpty() || imageWidth <= 0 || imageHeight <= 0) {
            return ParsedPageResult(BillSource.UNKNOWN, emptyList())
        }

        val normalizedLines = lines
            .map { it.copy(text = normalizeText(it.text)) }
            .filter { it.text.isNotBlank() }
            .sortedWith(compareBy<OcrLine> { it.top }.thenBy { it.left })

        val source = detectBillSource(normalizedLines)
        val chromeFiltered = filterChromeLines(normalizedLines, imageWidth, imageHeight)
        val filteredLines = mergeHorizontalRefundFragments(chromeFiltered, imageWidth)
        val monthHeaders = extractMonthHeaders(filteredLines, fallbackDate)

        val listItems = parseListLayout(
            lines = filteredLines,
            monthHeaders = monthHeaders,
            imageWidth = imageWidth,
            fallbackDate = fallbackDate,
            source = source,
            expenseCategories = expenseCategories,
            incomeCategories = incomeCategories,
            filterConfig = filterConfig,
            sourceImageIndex = sourceImageIndex,
            zoneId = zoneId
        )

        if (listItems.isNotEmpty()) {
            return ParsedPageResult(source = source, items = listItems)
        }

        val detailItem = parseDetailLayoutFallback(
            lines = filteredLines,
            imageWidth = imageWidth,
            fallbackDate = fallbackDate,
            source = source,
            expenseCategories = expenseCategories,
            incomeCategories = incomeCategories,
            filterConfig = filterConfig,
            sourceImageIndex = sourceImageIndex,
            zoneId = zoneId
        )
        return ParsedPageResult(
            source = source,
            items = listOfNotNull(detailItem)
        )
    }

    private fun detectBillSource(lines: List<OcrLine>): BillSource {
        val fullText = lines.joinToString(" ") { it.text }
        var wechatScore = 0
        var alipayScore = 0

        listOf("零钱", "微信红包", "扫二维码付款", "微信支付", "群收款", "零钱通").forEach {
            if (fullText.contains(it)) wechatScore += 2
        }
        listOf("花呗", "余额宝", "支付宝", "收款码", "亲情卡", "蚂蚁").forEach {
            if (fullText.contains(it)) alipayScore += 2
        }
        if (alipayCategoryTags.any { fullText.contains(it) }) {
            alipayScore += 2
        }

        return when {
            wechatScore > alipayScore -> BillSource.WECHAT
            alipayScore > wechatScore -> BillSource.ALIPAY
            else -> BillSource.UNKNOWN
        }
    }

    private fun filterChromeLines(
        lines: List<OcrLine>,
        imageWidth: Int,
        imageHeight: Int
    ): List<OcrLine> {
        val statusBarLimit = (imageHeight * 0.032f).toInt().coerceAtMost((imageWidth * 0.08f).toInt())
        return lines.filterNot { line ->
            val t = line.text.trim()
            val isStatusBar = line.top < statusBarLimit && (
                clockOnlyRegex.matches(t) ||
                    t.endsWith("%") ||
                    t == "5G" || t == "4G" || t == "HD"
                )
            val isSummaryBar = (t.contains("支出") && t.contains("收入")) ||
                ((t.startsWith("支出") || t.startsWith("共支出")) && t.contains("¥") && t.length <= 28)
            val isNavChrome = t in navChromeKeywords && line.width < imageWidth * 0.35f
            isStatusBar || isSummaryBar || isNavChrome
        }
    }

    private data class MonthHeader(val topY: Int, val yearMonth: YearMonth)

    private fun extractMonthHeaders(
        lines: List<OcrLine>,
        fallbackDate: LocalDate
    ): List<MonthHeader> {
        val headers = mutableListOf<MonthHeader>()
        lines.forEach { line ->
            val t = line.text.trim()
            yearMonthHeaderRegex.matchEntire(t)?.let { m ->
                val y = m.groupValues[1].toIntOrNull()
                val mon = m.groupValues[2].toIntOrNull()
                if (y != null && mon != null && mon in 1..12) {
                    headers.add(MonthHeader(line.top, YearMonth.of(y, mon)))
                }
                return@forEach
            }
            shortMonthHeaderRegex.matchEntire(t)?.let { m ->
                val mon = m.groupValues[1].toIntOrNull()
                if (mon != null && mon in 1..12) {
                    val guessedYear = if (mon > fallbackDate.monthValue) {
                        fallbackDate.year - 1
                    } else {
                        fallbackDate.year
                    }
                    headers.add(MonthHeader(line.top, YearMonth.of(guessedYear, mon)))
                }
            }
        }
        return headers.sortedBy { it.topY }
    }

    private data class AmountMatch(
        val line: OcrLine,
        val sign: Char?,
        val cents: Long
    )

    private fun parseAmountAnchor(line: OcrLine, imageWidth: Int): AmountMatch? {
        if (line.left < imageWidth * 0.42f) return null
        val t = line.text.trim()
        if (clockOnlyRegex.matches(t)) return null
        val m = amountLineRegex.matchEntire(t) ?: return null

        val signChar = m.groupValues[1].firstOrNull()
        val hasCurrencySymbol = t.contains("¥") || t.contains("￥")
        val decimalPart = m.groupValues[3]
        if (decimalPart.isEmpty() && signChar == null && !hasCurrencySymbol) {
            return null
        }

        val intDigits = m.groupValues[2].replace(",", "")
        val numStr = intDigits + decimalPart
        val cents = parseDecimalStringToCents(numStr) ?: return null
        if (cents <= 0L) return null
        return AmountMatch(line = line, sign = signChar, cents = cents)
    }

    private fun parseListLayout(
        lines: List<OcrLine>,
        monthHeaders: List<MonthHeader>,
        imageWidth: Int,
        fallbackDate: LocalDate,
        source: BillSource,
        expenseCategories: List<String>,
        incomeCategories: List<String>,
        filterConfig: BillFilterConfig,
        sourceImageIndex: Int,
        zoneId: ZoneId
    ): List<RecognizedBillItem> {
        val anchors = lines.mapNotNull { parseAmountAnchor(it, imageWidth) }
            .sortedBy { it.line.top }
        if (anchors.isEmpty()) return emptyList()

        val items = mutableListOf<RecognizedBillItem>()
        for (i in anchors.indices) {
            val anchor = anchors[i]
            val lineH = anchor.line.height.coerceAtLeast(24)
            val prevBottom = if (i > 0) anchors[i - 1].line.centerY + lineH / 2 else Int.MIN_VALUE
            val nextTop = if (i + 1 < anchors.size) anchors[i + 1].line.top - lineH / 2 else Int.MAX_VALUE

            val windowTop = max(prevBottom, anchor.line.top - (lineH * 1.4f).toInt())
            val maxRowSpan = max(lineH * 6, (imageWidth * 0.28f).toInt())
            val windowBottom = minOf(nextTop, anchor.line.bottom + maxRowSpan)

            val leftLines = lines.filter { l ->
                l !== anchor.line &&
                    l.centerX < anchor.line.left &&
                    l.left < imageWidth * 0.55f &&
                    l.centerY in windowTop..windowBottom &&
                    yearMonthHeaderRegex.matchEntire(l.text) == null &&
                    shortMonthHeaderRegex.matchEntire(l.text) == null
            }.sortedWith(compareBy<OcrLine> { it.top }.thenBy { it.left })

            var timestampMillis: Long? = null
            var timestampLine: OcrLine? = null
            val activeHeaderYear = monthHeaders
                .lastOrNull { it.topY <= anchor.line.centerY }
                ?.yearMonth?.year

            for (l in leftLines) {
                val parsedTs = parseTimestamp(l.text, activeHeaderYear, fallbackDate, zoneId)
                if (parsedTs != null) {
                    timestampMillis = parsedTs
                    timestampLine = l
                    break
                }
            }
            if (timestampMillis == null) continue

            // Right-column subtext under this amount (e.g., 交易关闭, 已退款(¥2.11), 已全额退款, 扣款/还款方式)
            val rightSubtextLines = lines.filter { l ->
                l !== anchor.line &&
                    l.right >= imageWidth * 0.58f &&
                    l.left >= imageWidth * 0.25f &&
                    l.top >= anchor.line.bottom - (lineH * 0.5f).toInt() &&
                    l.centerY <= windowBottom &&
                    parseAmountAnchor(l, imageWidth) == null
            }.sortedBy { it.top }

            val subtextSet = rightSubtextLines.toSet()

            // Left-column description & Alipay category tag hint (exclude refund/status badges)
            val descCandidates = mutableListOf<String>()
            var platformHint = ""
            for (l in leftLines) {
                if (l === timestampLine || l in subtextSet) continue
                val txt = l.text.trim()
                if (txt.isEmpty() || isRefundOrStatusSubtext(txt)) continue
                if (txt in alipayCategoryTags) {
                    platformHint = txt
                    continue
                }
                val cleaned = cleanOcrLeadingArtifact(txt)
                if (cleaned.isNotEmpty() &&
                    !isRefundOrStatusSubtext(cleaned) &&
                    parseTimestamp(cleaned, activeHeaderYear, fallbackDate, zoneId) == null
                ) {
                    descCandidates.add(cleaned)
                }
            }

            val rawDescription = descCandidates.joinToString(" · ")
                .ifBlank { platformHint }
                .ifBlank { if (anchor.sign == '+') "转入/收款" else "消费支出" }

            val subtextCombined = rightSubtextLines.joinToString(" ") { it.text }

            // If right subtext displays "已退款(...)" under the original charge (and no '+'),
            // keep it as EXPENSE for its full amount even if OCR missed the thin '-'.
            // The actual refund credit appears later as its own standalone INCOME transaction.
            val hasChargeRefundSubtext = rightSubtextLines.any { isRefundTagText(it.text) }
            val type = if (hasChargeRefundSubtext && anchor.sign != '+') {
                TransactionEntity.TYPE_EXPENSE
            } else {
                resolveTransactionType(anchor.sign, rawDescription, subtextCombined)
            }

            val filterReason = BillTransferFilter.classifyFilterReason(
                description = rawDescription,
                extraContext = subtextCombined,
                config = filterConfig
            )

            val availCats = if (type == TransactionEntity.TYPE_EXPENSE) expenseCategories else incomeCategories
            val suggestedCategory = BillTransferFilter.suggestCategory(
                description = rawDescription,
                type = type,
                availableCategories = availCats,
                platformHint = platformHint
            )

            items.add(
                RecognizedBillItem(
                    source = source,
                    type = type,
                    amountInCents = anchor.cents,
                    timestamp = timestampMillis,
                    rawDescription = rawDescription,
                    extraSubtext = subtextCombined,
                    note = rawDescription,
                    manualCategory = suggestedCategory,
                    suggestedCategory = suggestedCategory,
                    sourceImageIndex = sourceImageIndex,
                    selected = filterReason == null,
                    filterReason = filterReason
                )
            )
        }

        return items
    }

    private fun parseDetailLayoutFallback(
        lines: List<OcrLine>,
        imageWidth: Int,
        fallbackDate: LocalDate,
        source: BillSource,
        expenseCategories: List<String>,
        incomeCategories: List<String>,
        filterConfig: BillFilterConfig,
        sourceImageIndex: Int,
        zoneId: ZoneId
    ): RecognizedBillItem? {
        var timestampMillis: Long? = null
        var timeLineIndex = -1
        for (idx in lines.indices) {
            val l = lines[idx]
            val direct = parseTimestamp(l.text, fallbackDate.year, fallbackDate, zoneId)
            if (direct != null) {
                timestampMillis = direct
                timeLineIndex = idx
                break
            }
            if (detailTimeLabels.any { l.text.contains(it) }) {
                val sameRow = lines.firstOrNull { cand ->
                    cand !== l && abs(cand.centerY - l.centerY) <= max(l.height, cand.height)
                }
                val fromRow = sameRow?.let { parseTimestamp(it.text, fallbackDate.year, fallbackDate, zoneId) }
                val fromNext = lines.getOrNull(idx + 1)?.let { parseTimestamp(it.text, fallbackDate.year, fallbackDate, zoneId) }
                timestampMillis = fromRow ?: fromNext
                if (timestampMillis != null) {
                    timeLineIndex = idx
                    break
                }
            }
        }
        if (timestampMillis == null) return null

        val heroMatch = lines.mapNotNull { l ->
            val t = l.text.trim()
            if (clockOnlyRegex.matches(t)) return@mapNotNull null
            val m = amountLineRegex.matchEntire(t) ?: return@mapNotNull null
            val sign = m.groupValues[1].firstOrNull()
            val dec = m.groupValues[3]
            val hasSym = t.contains("¥") || t.contains("￥")
            if (dec.isEmpty() && sign == null && !hasSym) return@mapNotNull null
            val cents = parseDecimalStringToCents(m.groupValues[2].replace(",", "") + dec)
                ?: return@mapNotNull null
            if (cents <= 0L) return@mapNotNull null
            Triple(AmountMatch(l, sign, cents), l.height, sign != null)
        }.sortedWith(
            compareByDescending<Triple<AmountMatch, Int, Boolean>> { it.third }
                .thenByDescending { it.second }
        ).firstOrNull()?.first ?: return null

        var desc = ""
        val goodsLabels = listOf("商品说明", "商品", "商户全称", "收款方", "付款方", "对方账户")
        for (idx in lines.indices) {
            val l = lines[idx]
            if (goodsLabels.any { l.text.startsWith(it) || l.text.contains("$it:") }) {
                val inlineVal = l.text.substringAfter(":", "").trim()
                if (inlineVal.isNotEmpty()) {
                    desc = inlineVal
                    break
                }
                val sameRowVal = lines.firstOrNull { cand ->
                    cand !== l && cand.left > l.right - 20 &&
                        abs(cand.centerY - l.centerY) <= max(l.height, cand.height)
                }?.text?.trim().orEmpty()
                if (sameRowVal.isNotEmpty()) {
                    desc = sameRowVal
                    break
                }
            }
        }

        val merchantAboveHero = lines.filter { l ->
            l.top < heroMatch.line.top &&
                l.width < imageWidth * 0.9f &&
                l.text !in navChromeKeywords &&
                !l.text.contains("详情") &&
                !l.text.contains("交易成功")
        }.sortedByDescending { it.top }
            .firstOrNull()?.text?.trim().orEmpty()

        if (desc.isBlank()) {
            desc = merchantAboveHero
        }
        if (desc.isBlank() && timeLineIndex >= 0) {
            desc = lines.firstOrNull { it !== heroMatch.line }?.text.orEmpty()
        }
        val cleanDesc = cleanOcrLeadingArtifact(desc).ifBlank { "账单详情" }

        val fullContext = lines.joinToString(" ") { it.text }
        val type = resolveTransactionType(heroMatch.sign, cleanDesc, fullContext)
        val filterReason = BillTransferFilter.classifyFilterReason(
            description = cleanDesc,
            extraContext = fullContext,
            config = filterConfig
        )

        val availCats = if (type == TransactionEntity.TYPE_EXPENSE) expenseCategories else incomeCategories
        val suggested = BillTransferFilter.suggestCategory(
            description = cleanDesc,
            type = type,
            availableCategories = availCats,
            platformHint = merchantAboveHero
        )

        return RecognizedBillItem(
            source = source,
            type = type,
            amountInCents = heroMatch.cents,
            timestamp = timestampMillis,
            rawDescription = cleanDesc,
            extraSubtext = fullContext,
            note = cleanDesc,
            manualCategory = suggested,
            suggestedCategory = suggested,
            sourceImageIndex = sourceImageIndex,
            selected = filterReason == null,
            filterReason = filterReason
        )
    }

    private fun isRefundTagText(text: String): Boolean {
        val norm = normalizeText(text)
        return partialRefundTagRegex.containsMatchIn(norm) ||
            norm.contains("已全额退款") ||
            norm.contains("全额退款") ||
            norm == "已退款"
    }

    private fun isRefundOrStatusSubtext(text: String): Boolean {
        val norm = normalizeText(text)
        if (partialRefundTagRegex.containsMatchIn(norm)) return true
        return norm.contains("已全额退款") ||
            norm.contains("全额退款") ||
            norm == "退款成功" ||
            norm == "已退款" ||
            norm.contains("已存入零钱") ||
            norm.contains("交易关闭") ||
            norm.contains("支付失败") ||
            norm.contains("已撤销")
    }

    private fun mergeHorizontalRefundFragments(lines: List<OcrLine>, imageWidth: Int): List<OcrLine> {
        if (lines.size <= 1) return lines
        val consumed = BooleanArray(lines.size)
        val out = mutableListOf<OcrLine>()

        for (i in lines.indices) {
            if (consumed[i]) continue
            var cur = lines[i]
            val t = cur.text.trim()
            if ((t.contains("已退款") || t.contains("部分退款") || t == "退款") &&
                cur.right >= imageWidth * 0.35f &&
                !partialRefundTagRegex.containsMatchIn(t)
            ) {
                val maxGap = (cur.height * 2.5f).toInt().coerceAtLeast(60)
                val neighborIdx = lines.indices.firstOrNull { j ->
                    !consumed[j] && j != i &&
                        lines[j].left >= cur.right - 12 &&
                        lines[j].left - cur.right <= maxGap &&
                        abs(lines[j].centerY - cur.centerY) <= max(cur.height, lines[j].height) * 0.65f
                }
                if (neighborIdx != null) {
                    val nb = lines[neighborIdx]
                    val combined = normalizeText("${cur.text}${nb.text}")
                    if (partialRefundTagRegex.containsMatchIn(combined) || combined.contains("全额退款")) {
                        cur = OcrLine(
                            text = combined,
                            left = minOf(cur.left, nb.left),
                            top = minOf(cur.top, nb.top),
                            right = maxOf(cur.right, nb.right),
                            bottom = maxOf(cur.bottom, nb.bottom)
                        )
                        consumed[neighborIdx] = true
                    }
                }
            }
            consumed[i] = true
            out.add(cur)
        }
        return out
    }

    private fun resolveTransactionType(sign: Char?, description: String, subtext: String): String {
        if (sign == '+') return TransactionEntity.TYPE_INCOME
        if (sign == '-') return TransactionEntity.TYPE_EXPENSE

        if (expenseOverrideCues.any { description.contains(it) }) {
            return TransactionEntity.TYPE_EXPENSE
        }
        if (incomeDescriptionCues.any { description.contains(it) } ||
            subtext.contains("收款成功")
        ) {
            return TransactionEntity.TYPE_INCOME
        }
        return TransactionEntity.TYPE_EXPENSE
    }

    internal fun parseTimestamp(
        raw: String,
        headerYear: Int?,
        fallbackDate: LocalDate,
        zoneId: ZoneId
    ): Long? {
        val text = normalizeText(raw)

        fullDateTimeRegex.find(text)?.let { m ->
            val y = m.groupValues[1].toIntOrNull() ?: return null
            val mo = m.groupValues[2].toIntOrNull() ?: return null
            val d = m.groupValues[3].toIntOrNull() ?: return null
            val h = m.groupValues[4].toIntOrNull() ?: return null
            val min = m.groupValues[5].toIntOrNull() ?: return null
            val sec = m.groupValues[6].toIntOrNull() ?: 0
            return toEpochMillisSafe(y, mo, d, h, min, sec, zoneId)
        }

        monthDayTimeRegex.find(text)?.let { m ->
            val mo = m.groupValues[1].toIntOrNull() ?: return null
            val d = m.groupValues[2].toIntOrNull() ?: return null
            val h = m.groupValues[3].toIntOrNull() ?: return null
            val min = m.groupValues[4].toIntOrNull() ?: return null
            val sec = m.groupValues[5].toIntOrNull() ?: 0
            val year = headerYear ?: if (mo > fallbackDate.monthValue) {
                fallbackDate.year - 1
            } else {
                fallbackDate.year
            }
            return toEpochMillisSafe(year, mo, d, h, min, sec, zoneId)
        }

        relativeDateTimeRegex.find(text)?.let { m ->
            val date = when (m.groupValues[1]) {
                "今天" -> fallbackDate
                "昨天" -> fallbackDate.minusDays(1)
                "前天" -> fallbackDate.minusDays(2)
                else -> fallbackDate
            }
            val h = m.groupValues[2].toIntOrNull() ?: return null
            val min = m.groupValues[3].toIntOrNull() ?: return null
            val sec = m.groupValues[4].toIntOrNull() ?: 0
            if (h !in 0..23 || min !in 0..59 || sec !in 0..59) return null
            return LocalDateTime.of(date, LocalTime.of(h, min, sec))
                .atZone(zoneId)
                .toInstant()
                .toEpochMilli()
        }

        return null
    }

    private fun toEpochMillisSafe(
        year: Int,
        month: Int,
        day: Int,
        hour: Int,
        minute: Int,
        second: Int,
        zoneId: ZoneId
    ): Long? {
        if (year !in 2000..2100 || month !in 1..12 || day !in 1..31 ||
            hour !in 0..23 || minute !in 0..59 || second !in 0..59
        ) {
            return null
        }
        return runCatching {
            LocalDateTime.of(year, month, day, hour, minute, second)
                .atZone(zoneId)
                .toInstant()
                .toEpochMilli()
        }.getOrNull()
    }

    internal fun parseDecimalStringToCents(raw: String): Long? {
        val cleaned = raw.replace(",", "").trim()
        if (cleaned.isEmpty()) return null
        val value = cleaned.toDoubleOrNull() ?: return null
        if (value <= 0.0 || value.isNaN() || value.isInfinite()) return null
        val cents = (value * 100.0).roundToLong()
        return if (cents > 0L) cents else null
    }

    private fun cleanOcrLeadingArtifact(raw: String): String {
        val t = raw.trim()
        return if (t.length > 2 && t[1] == ' ' && !t[0].isLetterOrDigit()) {
            t.substring(2).trim()
        } else {
            t
        }
    }

    internal fun normalizeText(raw: String): String {
        return raw
            .replace('−', '-')
            .replace('–', '-')
            .replace('—', '-')
            .replace('－', '-')
            .replace('＋', '+')
            .replace('（', '(')
            .replace('）', ')')
            .replace('【', '[')
            .replace('】', ']')
            .replace('￥', '¥')
            .replace('，', ',')
            .replace('：', ':')
            .replace(Regex("""\s+"""), " ")
            .trim()
    }
}
