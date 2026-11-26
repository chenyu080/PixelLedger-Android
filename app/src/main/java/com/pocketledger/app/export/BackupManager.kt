package com.pocketledger.app.export

import android.content.Context
import android.net.Uri
import com.pocketledger.app.data.BudgetBackupSnapshot
import com.pocketledger.app.data.BudgetPreferences
import com.pocketledger.app.data.CategoryPreferences
import com.pocketledger.app.data.ThemeMode
import com.pocketledger.app.data.ThemePreferences
import com.pocketledger.app.data.TransactionDao
import com.pocketledger.app.data.TransactionEntity
import com.pocketledger.app.ui.Formatters
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.nio.charset.StandardCharsets
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

data class RestoreResult(
    val importedTransactions: Int,
    val skippedDuplicates: Int,
    val restoredSettings: Boolean
)

object BackupManager {

    private const val BACKUP_FORMAT_VERSION = 2

    fun suggestedJsonFileName(): String {
        val date = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.US))
        return "像素记账_备份_$date.json"
    }

    fun suggestedCsvFileName(): String {
        val date = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.US))
        return "像素记账_账单明细_$date.csv"
    }

    suspend fun exportJsonBackup(
        context: Context,
        uri: Uri,
        dao: TransactionDao,
        budgetPrefs: BudgetPreferences,
        categoryPrefs: CategoryPreferences,
        themePrefs: ThemePreferences
    ): Int {
        val transactions = dao.getAllTransactionsOnce()
        val budgetSnapshot = budgetPrefs.exportSnapshot()

        val root = JSONObject().apply {
            put("app", "PocketLedger")
            put("version", BACKUP_FORMAT_VERSION)
            put("exportedAt", System.currentTimeMillis())
            put("themeMode", themePrefs.getThemeMode().key)

            put("expenseCategories", JSONArray(categoryPrefs.getExpenseCategories()))
            put("incomeCategories", JSONArray(categoryPrefs.getIncomeCategories()))

            put(
                "budgets",
                JSONObject().apply {
                    put("defaultBudgetInCents", budgetSnapshot.defaultBudgetInCents)
                    put("warningThresholdPercent", budgetSnapshot.warningThresholdPercent)
                    put(
                        "monthOverrides",
                        JSONObject().apply {
                            budgetSnapshot.monthOverrides.forEach { (k, v) -> put(k, v) }
                        }
                    )
                    put(
                        "categoryBudgets",
                        JSONObject().apply {
                            budgetSnapshot.categoryBudgets.forEach { (k, v) -> put(k, v) }
                        }
                    )
                }
            )

            val txArray = JSONArray()
            transactions.forEach { tx ->
                txArray.put(
                    JSONObject().apply {
                        put("type", tx.type)
                        put("amountInCents", tx.amountInCents)
                        put("category", tx.category)
                        put("note", tx.note)
                        put("timestamp", tx.timestamp)
                    }
                )
            }
            put("transactions", txArray)
        }

        val stream = context.contentResolver.openOutputStream(uri)
            ?: throw IllegalStateException("无法打开目标文件")
        stream.use { out ->
            OutputStreamWriter(out, StandardCharsets.UTF_8).use { writer ->
                writer.write(root.toString(2))
                writer.flush()
            }
        }
        return transactions.size
    }

    suspend fun importJsonBackup(
        context: Context,
        uri: Uri,
        dao: TransactionDao,
        budgetPrefs: BudgetPreferences,
        categoryPrefs: CategoryPreferences,
        themePrefs: ThemePreferences,
        replaceExisting: Boolean
    ): RestoreResult {
        val stream = context.contentResolver.openInputStream(uri)
            ?: throw IllegalStateException("无法读取所选备份文件")
        val content = stream.use { input ->
            BufferedReader(InputStreamReader(input, StandardCharsets.UTF_8)).use { it.readText() }
        }

        val root = JSONObject(content)
        val txArray = root.optJSONArray("transactions")
            ?: throw IllegalArgumentException("备份文件格式无效：缺少 transactions 数据")

        val parsed = mutableListOf<TransactionEntity>()
        for (i in 0 until txArray.length()) {
            val item = txArray.optJSONObject(i) ?: continue
            val type = item.optString("type").trim()
            val amount = item.optLong("amountInCents", 0L)
            val category = item.optString("category").trim()
            val note = item.optString("note", "").trim()
            val timestamp = item.optLong("timestamp", 0L)

            if ((type == TransactionEntity.TYPE_EXPENSE || type == TransactionEntity.TYPE_INCOME) &&
                amount > 0L &&
                category.isNotEmpty() &&
                timestamp > 0L
            ) {
                parsed.add(
                    TransactionEntity(
                        id = 0L,
                        type = type,
                        amountInCents = amount,
                        category = category,
                        note = note,
                        timestamp = timestamp
                    )
                )
            }
        }

        var insertedCount = 0
        var skippedCount = 0

        if (replaceExisting) {
            dao.deleteAll()
            if (parsed.isNotEmpty()) {
                dao.insertAll(parsed)
                insertedCount = parsed.size
            }
        } else {
            val existing = dao.getAllTransactionsOnce()
            val existingKeys = existing.map { txKey(it) }.toMutableSet()
            val toInsert = mutableListOf<TransactionEntity>()
            parsed.forEach { tx ->
                val key = txKey(tx)
                if (existingKeys.add(key)) {
                    toInsert.add(tx)
                } else {
                    skippedCount += 1
                }
            }
            if (toInsert.isNotEmpty()) {
                dao.insertAll(toInsert)
                insertedCount = toInsert.size
            }
        }

        var restoredSettings = false

        root.optJSONArray("expenseCategories")?.let { arr ->
            val list = jsonArrayToStrings(arr)
            if (list.isNotEmpty()) {
                if (replaceExisting) {
                    categoryPrefs.saveExpenseCategories(list)
                } else {
                    categoryPrefs.saveExpenseCategories(categoryPrefs.getExpenseCategories() + list)
                }
                restoredSettings = true
            }
        }

        root.optJSONArray("incomeCategories")?.let { arr ->
            val list = jsonArrayToStrings(arr)
            if (list.isNotEmpty()) {
                if (replaceExisting) {
                    categoryPrefs.saveIncomeCategories(list)
                } else {
                    categoryPrefs.saveIncomeCategories(categoryPrefs.getIncomeCategories() + list)
                }
                restoredSettings = true
            }
        }

        root.optJSONObject("budgets")?.let { bObj ->
            val overrides = linkedMapOf<String, Long>()
            bObj.optJSONObject("monthOverrides")?.let { mObj ->
                val keys = mObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    overrides[k] = mObj.optLong(k, 0L)
                }
            }
            val catBudgets = linkedMapOf<String, Long>()
            bObj.optJSONObject("categoryBudgets")?.let { cObj ->
                val keys = cObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val v = cObj.optLong(k, 0L)
                    if (v > 0L) catBudgets[k] = v
                }
            }

            if (replaceExisting) {
                budgetPrefs.restoreSnapshot(
                    BudgetBackupSnapshot(
                        defaultBudgetInCents = bObj.optLong("defaultBudgetInCents", 0L),
                        warningThresholdPercent = bObj.optInt(
                            "warningThresholdPercent",
                            BudgetPreferences.DEFAULT_WARNING_THRESHOLD
                        ),
                        monthOverrides = overrides,
                        categoryBudgets = catBudgets
                    )
                )
            } else {
                val current = budgetPrefs.exportSnapshot()
                val mergedOverrides = current.monthOverrides.toMutableMap().apply {
                    overrides.forEach { (k, v) -> putIfAbsent(k, v) }
                }
                val mergedCat = current.categoryBudgets.toMutableMap().apply {
                    catBudgets.forEach { (k, v) -> putIfAbsent(k, v) }
                }
                budgetPrefs.restoreSnapshot(
                    BudgetBackupSnapshot(
                        defaultBudgetInCents = if (current.defaultBudgetInCents > 0L) {
                            current.defaultBudgetInCents
                        } else {
                            bObj.optLong("defaultBudgetInCents", 0L)
                        },
                        warningThresholdPercent = current.warningThresholdPercent,
                        monthOverrides = mergedOverrides,
                        categoryBudgets = mergedCat
                    )
                )
            }
            restoredSettings = true
        }

        if (replaceExisting && root.has("themeMode")) {
            themePrefs.setThemeMode(ThemeMode.fromKey(root.optString("themeMode")))
        }

        return RestoreResult(
            importedTransactions = insertedCount,
            skippedDuplicates = skippedCount,
            restoredSettings = restoredSettings
        )
    }

    suspend fun exportCsv(
        context: Context,
        uri: Uri,
        dao: TransactionDao
    ): Int {
        val transactions = dao.getAllTransactionsOnce()
        val stream = context.contentResolver.openOutputStream(uri)
            ?: throw IllegalStateException("无法打开目标文件")
        stream.use { out ->
            // UTF-8 BOM 确保 Windows Excel 直接双击打开中文不乱码
            out.write(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()))
            OutputStreamWriter(out, StandardCharsets.UTF_8).use { writer ->
                writer.appendLine("时间,类型,原因分类,金额(元),备注")
                transactions.forEach { tx ->
                    val timeStr = Formatters.formatDateTime(tx.timestamp)
                    val typeStr = if (tx.isExpense) "支出" else "收入"
                    val amountYuan = String.format(Locale.US, "%.2f", tx.amountInCents / 100.0)
                    writer.appendLine(
                        listOf(
                            csvEscape(timeStr),
                            csvEscape(typeStr),
                            csvEscape(tx.category),
                            amountYuan,
                            csvEscape(tx.note)
                        ).joinToString(",")
                    )
                }
                writer.flush()
            }
        }
        return transactions.size
    }

    private fun txKey(tx: TransactionEntity): String {
        return "${tx.timestamp}|${tx.type}|${tx.amountInCents}|${tx.category}|${tx.note}"
    }

    private fun jsonArrayToStrings(arr: JSONArray): List<String> {
        val list = mutableListOf<String>()
        for (i in 0 until arr.length()) {
            val s = arr.optString(i).trim()
            if (s.isNotEmpty() && s !in list) list.add(s)
        }
        return list
    }

    private fun csvEscape(value: String): String {
        val quote = '"'
        val needsQuotes = value.contains(',') ||
            value.contains(quote) ||
            value.contains('\n') ||
            value.contains('\r')
        return if (needsQuotes) {
            val escaped = value.replace("\"", "\"\"")
            "\"$escaped\""
        } else {
            value
        }
    }
}
