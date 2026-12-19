package com.pocketledger.app.ocr

import java.util.UUID

/**
 * Single OCR text line with pixel bounding box in the source/assembled screenshot coordinate space.
 */
data class OcrLine(
    val text: String,
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int
) {
    val width: Int get() = (right - left).coerceAtLeast(1)
    val height: Int get() = (bottom - top).coerceAtLeast(1)
    val centerX: Int get() = (left + right) / 2
    val centerY: Int get() = (top + bottom) / 2
}

enum class BillSource {
    ALIPAY,
    WECHAT,
    UNKNOWN
}

enum class CategoryAssignMode {
    /** Mode 1: user picks/adjusts each item's category individually. */
    MANUAL,
    /** Mode 2: unify all imported items under "账单识别" and keep bill description in note. */
    UNIFIED_BILL_SCAN
}

enum class FilterReason {
    BANK_CARD_TRANSFER,
    WALLET_MUTUAL_TRANSFER,
    HUABEI_CREDIT_REPAY,
    CLOSED_OR_FAILED,
    CUSTOM_KEYWORD
}

/**
 * User-configurable rules controlling which non-consumption / internal transfers
 * are automatically filtered during bill recognition.
 */
data class BillFilterConfig(
    val filterBankCardTransfer: Boolean = true,
    val filterWalletMutualTransfer: Boolean = true,
    val filterHuabeiAndCreditRepay: Boolean = true,
    val filterClosedOrFailed: Boolean = true,
    val customKeywords: List<String> = emptyList()
)

data class DuplicateMatch(
    val existingId: Long,
    val existingTimestamp: Long,
    val existingCategory: String,
    val existingNote: String
)

data class RecognizedBillItem(
    val id: String = UUID.randomUUID().toString(),
    val source: BillSource,
    val type: String,
    val amountInCents: Long,
    val timestamp: Long,
    val rawDescription: String,
    val extraSubtext: String = "",
    val note: String,
    val manualCategory: String,
    val suggestedCategory: String,
    val sourceImageIndex: Int = 0,
    val duplicateMatch: DuplicateMatch? = null,
    val selected: Boolean = true,
    val filterReason: FilterReason? = null
) {
    val isDuplicate: Boolean get() = duplicateMatch != null
}

data class BillRecognitionBatchResult(
    val activeItems: List<RecognizedBillItem>,
    val filteredItems: List<RecognizedBillItem>,
    val mergedOverlapCount: Int,
    val processedImageCount: Int,
    val failedImageCount: Int
)

data class BillRecognitionUiState(
    val isProcessing: Boolean = false,
    val progressCurrent: Int = 0,
    val progressTotal: Int = 0,
    val result: BillRecognitionBatchResult? = null,
    val errorMessage: String? = null
)
