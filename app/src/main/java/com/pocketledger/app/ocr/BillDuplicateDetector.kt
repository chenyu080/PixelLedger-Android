package com.pocketledger.app.ocr

import com.pocketledger.app.data.TransactionEntity
import java.util.Locale
import kotlin.math.abs

/**
 * Two-stage duplicate detector:
 * 1. Merges overlapping records across multiple consecutive screenshots primarily by consumption timestamp
 *    (+/-60s or same minute), transaction type, and amount or description, with 1-to-1 per-image matching.
 * 2. Matches candidates against existing local Room transactions by timestamp (+/-60s or same minute),
 *    type, and amount or description.
 */
object BillDuplicateDetector {

    const val DEFAULT_TOLERANCE_MILLIS = 60_000L

    data class DetectionOutput(
        val activeItems: List<RecognizedBillItem>,
        val filteredItems: List<RecognizedBillItem>,
        val mergedOverlapCount: Int
    )

    private data class MergedSlot(
        var item: RecognizedBillItem,
        val seenImageIndices: MutableSet<Int>
    )

    fun deduplicateBatchAndMarkExisting(
        parsedItems: List<RecognizedBillItem>,
        existingTransactions: List<TransactionEntity>,
        toleranceMillis: Long = DEFAULT_TOLERANCE_MILLIS
    ): DetectionOutput {
        val rawActive = parsedItems.filter { it.filterReason == null }
        val rawFiltered = parsedItems.filter { it.filterReason != null }

        val (mergedActive, activeMerges) = mergeOverlapItems(rawActive)
        val (mergedFiltered, filteredMerges) = mergeOverlapItems(rawFiltered)

        val markedActive = mergedActive.map { item ->
            val match = findExistingDuplicate(item, existingTransactions, toleranceMillis)
            if (match != null) {
                item.copy(
                    duplicateMatch = match,
                    selected = false
                )
            } else {
                item
            }
        }.sortedByDescending { it.timestamp }

        val sortedFiltered = mergedFiltered.sortedByDescending { it.timestamp }

        return DetectionOutput(
            activeItems = markedActive,
            filteredItems = sortedFiltered,
            mergedOverlapCount = activeMerges + filteredMerges
        )
    }

    private fun mergeOverlapItems(items: List<RecognizedBillItem>): Pair<List<RecognizedBillItem>, Int> {
        val slots = mutableListOf<MergedSlot>()
        var mergedCount = 0

        for (candidate in items) {
            val crossImageSlot = slots.firstOrNull { slot ->
                candidate.sourceImageIndex !in slot.seenImageIndices &&
                    isSameTimeAndType(slot.item, candidate) &&
                    (slot.item.amountInCents == candidate.amountInCents ||
                        descriptionsMatch(slot.item.rawDescription, candidate.rawDescription))
            }

            if (crossImageSlot != null) {
                crossImageSlot.item = pickBetterItem(crossImageSlot.item, candidate)
                crossImageSlot.seenImageIndices.add(candidate.sourceImageIndex)
                mergedCount++
                continue
            }

            val sameImageSlot = slots.firstOrNull { slot ->
                candidate.sourceImageIndex in slot.seenImageIndices &&
                    isSameTimeAndType(slot.item, candidate) &&
                    slot.item.amountInCents == candidate.amountInCents &&
                    descriptionsMatch(slot.item.rawDescription, candidate.rawDescription)
            }

            if (sameImageSlot != null) {
                sameImageSlot.item = pickBetterItem(sameImageSlot.item, candidate)
                mergedCount++
            } else {
                slots.add(
                    MergedSlot(
                        item = candidate,
                        seenImageIndices = mutableSetOf(candidate.sourceImageIndex)
                    )
                )
            }
        }
        return slots.map { it.item } to mergedCount
    }

    private fun pickBetterItem(existing: RecognizedBillItem, candidate: RecognizedBillItem): RecognizedBillItem {
        val chosen = if (candidate.rawDescription.length > existing.rawDescription.length) {
            candidate
        } else {
            existing
        }
        return chosen.copy(id = existing.id)
    }

    private fun isSameTimeAndType(a: RecognizedBillItem, b: RecognizedBillItem): Boolean {
        if (a.type != b.type) return false
        return sameMinute(a.timestamp, b.timestamp) || abs(a.timestamp - b.timestamp) <= DEFAULT_TOLERANCE_MILLIS
    }

    private fun descriptionsMatch(a: String, b: String): Boolean {
        val na = normalizeDesc(a)
        val nb = normalizeDesc(b)
        if (na.isEmpty() || nb.isEmpty()) return true
        return na == nb || na.contains(nb) || nb.contains(na)
    }

    private fun normalizeDesc(raw: String): String {
        return raw.lowercase(Locale.ROOT)
            .replace(Regex("""[\s·\-_/()（）【】\[\]]+"""), "")
    }

    private fun findExistingDuplicate(
        item: RecognizedBillItem,
        existingTransactions: List<TransactionEntity>,
        toleranceMillis: Long
    ): DuplicateMatch? {
        val matched = existingTransactions.firstOrNull { tx ->
            if (tx.type != item.type) return@firstOrNull false
            val timeMatches = sameMinute(tx.timestamp, item.timestamp) ||
                abs(tx.timestamp - item.timestamp) <= toleranceMillis
            if (!timeMatches) return@firstOrNull false

            tx.amountInCents == item.amountInCents ||
                (tx.note.isNotBlank() && descriptionsMatch(tx.note, item.rawDescription))
        } ?: return null

        return DuplicateMatch(
            existingId = matched.id,
            existingTimestamp = matched.timestamp,
            existingCategory = matched.category,
            existingNote = matched.note
        )
    }

    private fun sameMinute(t1: Long, t2: Long): Boolean {
        return (t1 / 60_000L) == (t2 / 60_000L)
    }
}
