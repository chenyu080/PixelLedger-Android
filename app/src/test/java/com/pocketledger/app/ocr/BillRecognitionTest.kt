package com.pocketledger.app.ocr

import com.pocketledger.app.data.TransactionEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class BillRecognitionTest {

    private val testZone: ZoneId = ZoneId.of("Asia/Shanghai")
    private val fallbackDate: LocalDate = LocalDate.of(2026, 12, 18)

    @Test
    fun `parses wechat bill list with expenses, income red packet, relative date, and bank transfer filtering`() {
        val lines = listOf(
            OcrLine("2026年12月", 40, 140, 260, 190),
            OcrLine("支出 ¥125.00 收入 ¥88.00", 40, 200, 620, 240),

            // Item 1: expense today
            OcrLine("瑞幸咖啡", 140, 300, 360, 345),
            OcrLine("今天 09:18", 140, 355, 340, 390),
            OcrLine("-18.50", 860, 305, 1020, 350),

            // Item 2: income red packet
            OcrLine("微信红包-来自张三", 140, 460, 480, 505),
            OcrLine("12月17日 20:05", 140, 515, 410, 550),
            OcrLine("+88.00", 860, 465, 1020, 510),

            // Item 3: bank card withdrawal -> must be filtered
            OcrLine("零钱提现-到工商银行(8888)", 140, 620, 640, 665),
            OcrLine("12月16日 14:20", 140, 675, 410, 710),
            OcrLine("-500.00", 840, 625, 1020, 670)
        )

        val result = BillOcrParser.parseOcrLines(
            lines = lines,
            imageWidth = 1080,
            imageHeight = 2400,
            fallbackDate = fallbackDate,
            zoneId = testZone
        )

        assertEquals(BillSource.WECHAT, result.source)
        assertEquals(3, result.items.size)

        val coffee = result.items[0]
        assertEquals(TransactionEntity.TYPE_EXPENSE, coffee.type)
        assertEquals(1850L, coffee.amountInCents)
        assertEquals("餐饮", coffee.suggestedCategory)
        assertNull(coffee.filterReason)
        assertEquals(
            LocalDateTime.of(2026, 12, 18, 9, 18).atZone(testZone).toInstant().toEpochMilli(),
            coffee.timestamp
        )

        val redPacket = result.items[1]
        assertEquals(TransactionEntity.TYPE_INCOME, redPacket.type)
        assertEquals(8800L, redPacket.amountInCents)
        assertEquals("红包", redPacket.suggestedCategory)
        assertNull(redPacket.filterReason)

        val withdraw = result.items[2]
        assertEquals(FilterReason.BANK_CARD_TRANSFER, withdraw.filterReason)
        assertFalse(withdraw.selected)
    }

    @Test
    fun `treats refunded original charges as normal full expenses and standalone refunds as normal income`() {
        val lines = listOf(
            OcrLine("账单", 480, 70, 600, 120),
            OcrLine("2026年12月", 40, 180, 260, 225),

            // Original charge with refund tag underneath (even with dropped '-') -> stays full 669 EXPENSE
            OcrLine("美团外卖-麻辣烫", 140, 300, 480, 345),
            OcrLine("餐饮美食", 140, 352, 290, 385),
            OcrLine("12-18 12:10", 140, 392, 340, 425),
            OcrLine("6.69", 870, 305, 1020, 350),
            OcrLine("已退款(Y2.11)", 720, 360, 1020, 395),

            // Standalone subsequent refund credit -> normal 211 INCOME ("退款")
            OcrLine("退款-美团外卖-麻辣烫", 140, 480, 520, 525),
            OcrLine("12-18 12:40", 140, 535, 340, 570),
            OcrLine("+2.11", 870, 485, 1020, 530),

            // Full-refund tagged charge -> still recorded as normal EXPENSE (offset by standalone refund INCOME)
            OcrLine("淘宝订单-蓝牙耳机", 140, 640, 480, 685),
            OcrLine("12-17 18:00", 140, 695, 340, 730),
            OcrLine("-199.00", 830, 645, 1020, 690),
            OcrLine("已全额退款", 810, 700, 1020, 735),

            // Yu'e Bao auto transfer -> filtered as WALLET_MUTUAL_TRANSFER
            OcrLine("余额宝-自动转入", 140, 800, 460, 845),
            OcrLine("12-17 03:15", 140, 855, 340, 890),
            OcrLine("1,200.00", 810, 805, 1020, 850)
        )

        val result = BillOcrParser.parseOcrLines(
            lines = lines,
            imageWidth = 1080,
            imageHeight = 2400,
            fallbackDate = fallbackDate,
            zoneId = testZone
        )

        assertEquals(BillSource.ALIPAY, result.source)
        assertEquals(4, result.items.size)

        val originalExpense = result.items[0]
        assertNull(originalExpense.filterReason)
        assertEquals(TransactionEntity.TYPE_EXPENSE, originalExpense.type)
        assertEquals(669L, originalExpense.amountInCents)
        assertEquals("餐饮", originalExpense.suggestedCategory)
        assertEquals("美团外卖-麻辣烫", originalExpense.note)

        val refundIncome = result.items[1]
        assertNull(refundIncome.filterReason)
        assertEquals(TransactionEntity.TYPE_INCOME, refundIncome.type)
        assertEquals(211L, refundIncome.amountInCents)
        assertEquals("退款", refundIncome.suggestedCategory)

        val fullRefundCharge = result.items[2]
        assertNull(fullRefundCharge.filterReason)
        assertEquals(TransactionEntity.TYPE_EXPENSE, fullRefundCharge.type)
        assertEquals(19900L, fullRefundCharge.amountInCents)

        val yuebao = result.items[3]
        assertEquals(FilterReason.WALLET_MUTUAL_TRANSFER, yuebao.filterReason)
    }

    @Test
    fun `parses single transaction detail page fallback`() {
        val lines = listOf(
            OcrLine("账单详情", 420, 90, 660, 140),
            OcrLine("滴滴出行", 410, 260, 670, 310),
            OcrLine("-32.50", 390, 340, 690, 420),
            OcrLine("支付时间", 80, 640, 260, 680),
            OcrLine("2026-12-18 08:45:12", 560, 640, 1000, 680),
            OcrLine("商品说明", 80, 720, 260, 760),
            OcrLine("快车行程车费", 660, 720, 1000, 760)
        )

        val result = BillOcrParser.parseOcrLines(
            lines = lines,
            imageWidth = 1080,
            imageHeight = 2400,
            fallbackDate = fallbackDate,
            zoneId = testZone
        )

        assertEquals(1, result.items.size)
        val item = result.items.first()
        assertEquals(TransactionEntity.TYPE_EXPENSE, item.type)
        assertEquals(3250L, item.amountInCents)
        assertEquals("快车行程车费", item.rawDescription)
        assertEquals("交通", item.suggestedCategory)
    }

    @Test
    fun `deduplicates overlapping screenshots by timestamp even with OCR merchant typo`() {
        val tsOrder = LocalDateTime.of(2026, 12, 18, 18, 5, 0).atZone(testZone).toInstant().toEpochMilli()
        val tsCoffee = LocalDateTime.of(2026, 12, 18, 9, 18, 0).atZone(testZone).toInstant().toEpochMilli()
        val tsLunch = LocalDateTime.of(2026, 12, 18, 12, 30, 0).atZone(testZone).toInstant().toEpochMilli()

        val orderImg0 = RecognizedBillItem(
            source = BillSource.ALIPAY,
            type = TransactionEntity.TYPE_EXPENSE,
            amountInCents = 2500L,
            timestamp = tsOrder,
            rawDescription = "美团外卖-黄焖鸡",
            note = "美团外卖-黄焖鸡",
            manualCategory = "餐饮",
            suggestedCategory = "餐饮",
            sourceImageIndex = 0
        )
        val orderImg1Typo = orderImg0.copy(
            id = "img1-typo",
            rawDescription = "关团外卖-黄焖鸡",
            note = "关团外卖-黄焖鸡",
            sourceImageIndex = 1
        )
        val coffeeImg0 = RecognizedBillItem(
            source = BillSource.WECHAT,
            type = TransactionEntity.TYPE_EXPENSE,
            amountInCents = 1850L,
            timestamp = tsCoffee,
            rawDescription = "瑞幸咖啡",
            note = "瑞幸咖啡",
            manualCategory = "餐饮",
            suggestedCategory = "餐饮",
            sourceImageIndex = 0
        )
        val lunchSameAmountDiffTime = RecognizedBillItem(
            source = BillSource.WECHAT,
            type = TransactionEntity.TYPE_EXPENSE,
            amountInCents = 1850L,
            timestamp = tsLunch,
            rawDescription = "沙县小吃",
            note = "沙县小吃",
            manualCategory = "餐饮",
            suggestedCategory = "餐饮",
            sourceImageIndex = 1
        )

        val existingDb = listOf(
            TransactionEntity(
                id = 77L,
                type = TransactionEntity.TYPE_EXPENSE,
                amountInCents = 1850L,
                category = "餐饮",
                note = "瑞幸",
                timestamp = tsCoffee + 42_000L
            )
        )

        val output = BillDuplicateDetector.deduplicateBatchAndMarkExisting(
            parsedItems = listOf(orderImg0, orderImg1Typo, coffeeImg0, lunchSameAmountDiffTime),
            existingTransactions = existingDb
        )

        assertEquals(1, output.mergedOverlapCount)
        assertEquals(3, output.activeItems.size)

        val lunchOut = output.activeItems[1]
        val coffeeOut = output.activeItems[2]

        // Same amount (18.50) at 12:30 must NOT falsely match 09:18
        assertNull(lunchOut.duplicateMatch)
        assertTrue(lunchOut.selected)

        // 09:18 matched 09:18:42 in Room => flagged duplicate & defaulted unchecked
        assertNotNull(coffeeOut.duplicateMatch)
        assertEquals(77L, coffeeOut.duplicateMatch?.existingId)
        assertFalse(coffeeOut.selected)
    }

    @Test
    fun `filters huabei repayments, bank transfers, wallet transfers, and respects toggle config`() {
        val huabeiVariants = listOf(
            "花呗还款",
            "花呗-自动还款",
            "花呗-主动还款",
            "花呗账单还款",
            "还款-蚂蚁花呗",
            "借呗还款",
            "信用卡还款"
        )
        huabeiVariants.forEach { desc ->
            assertEquals(
                "Expected HUABEI_CREDIT_REPAY for: $desc",
                FilterReason.HUABEI_CREDIT_REPAY,
                BillTransferFilter.classifyFilterReason(desc)
            )
        }

        // Disabling Huabei filter lets Huabei repayments pass through
        val noHuabeiConfig = BillFilterConfig(filterHuabeiAndCreditRepay = false)
        assertNull(BillTransferFilter.classifyFilterReason("花呗-自动还款", config = noHuabeiConfig))

        // Disabling bank card filter lets withdrawals pass through while keeping wallet filter active
        val noBankConfig = BillFilterConfig(filterBankCardTransfer = false)
        assertNull(BillTransferFilter.classifyFilterReason("零钱提现-中国银行(1234)", config = noBankConfig))
        assertEquals(
            FilterReason.WALLET_MUTUAL_TRANSFER,
            BillTransferFilter.classifyFilterReason("余额宝-自动转入", config = noBankConfig)
        )

        // Custom keywords filter
        val customConfig = BillFilterConfig(customKeywords = listOf("亲属卡"))
        assertEquals(
            FilterReason.CUSTOM_KEYWORD,
            BillTransferFilter.classifyFilterReason("亲属卡扣款-家人", config = customConfig)
        )

        // Real expenses unaffected
        listOf("星巴克咖啡", "地铁出行乘车", "美团买药", "银行物业管理费").forEach { desc ->
            assertNull("Expected no filter reason for: $desc", BillTransferFilter.classifyFilterReason(desc))
        }
    }
}
