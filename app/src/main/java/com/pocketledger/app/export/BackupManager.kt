package com.pocketledger.app.export

import android.content.Context
import android.net.Uri
import com.pocketledger.app.data.AppCurrency
import com.pocketledger.app.data.AppLanguage
import com.pocketledger.app.data.BudgetBackupSnapshot
import com.pocketledger.app.data.BudgetPreferences
import com.pocketledger.app.data.CategoryPreferences
import com.pocketledger.app.data.LocalizationPreferences
import com.pocketledger.app.data.RecurringBill
import com.pocketledger.app.data.RecurringBillPreferences
import com.pocketledger.app.data.RecurringFrequency
import com.pocketledger.app.data.ThemeMode
import com.pocketledger.app.data.ThemePreferences
import com.pocketledger.app.data.TransactionDao
import com.pocketledger.app.data.TransactionEntity
import com.pocketledger.app.ui.AppStrings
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
import java.util.UUID

data class RestoreResult(
    val importedTransactions: Int,
    val skippedDuplicates: Int,
    val restoredSettings: Boolean
)

object BackupManager {

    private const val BACKUP_FORMAT_VERSION = 4

    fun suggestedJsonFileName(): String {
        val date = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.US))
        return AppStrings(Formatters.currentLanguage).jsonFileName(date)
    }

    fun suggestedCsvFileName(): String {
        val date = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.US))
        return AppStrings(Formatters.currentLanguage).csvFileName(date)
    }

    suspend fun exportJsonBackup(
        context: Context,
        uri: Uri,
        dao: TransactionDao,
        budgetPrefs: BudgetPreferences,
        categoryPrefs: CategoryPreferences,
        themePrefs: ThemePreferences,
        localizationPrefs: LocalizationPreferences,
        recurringPrefs: RecurringBillPreferences
    ): Int {
        val transactions = dao.getAllTransactionsOnce()
        val budgetSnapshot = budgetPrefs.exportSnapshot()
        val recurringBills = recurringPrefs.getAll()

        val root = JSONObject().apply {
            put("app", "PocketLedger")
            put("version", BACKUP_FORMAT_VERSION)
            put("exportedAt", System.currentTimeMillis())
            put("themeMode", themePrefs.getThemeMode().key)
            put("language", localizationPrefs.getLanguage().key)
            put("currency", localizationPrefs.getCurrency().code)

            put("expenseCategories", JSONArray(categoryPrefs.getExpenseCategories()))
            put("incomeCategories", JSONArray(categoryPrefs.getIncomeCategories()))

            put(
                "budgets",
                JSONObject().apply {
                    put("defaultBudgetInCents", budgetSnapshot.defaultBudgetInCents)
                    put("warningThresholdPercent", budgetSnapshot.warningThresholdPercent)
                    put("isCustomCycle", budgetSnapshot.isCustomCycle)
                    put("customStartDay", budgetSnapshot.customStartDay)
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

            val recurringArr = JSONArray()
            recurringBills.forEach { b ->
                recurringArr.put(
                    JSONObject().apply {
                        put("id", b.id)
                        put("title", b.title)
                        put("type", b.type)
                        put("amountInCents", b.amountInCents)
                        put("category", b.category)
                        put("note", b.note)
                        put("frequency", b.frequency.key)
                        put("dayOfPeriod", b.dayOfPeriod)
                        put("autoPost", b.autoPost)
                        put("enabled", b.enabled)
                        put("nextDueDateEpochDay", b.nextDueDateEpochDay)
                    }
                )
            }
            put("recurringBills", recurringArr)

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
            ?: throw IllegalStateException(AppStrings(Formatters.currentLanguage).cannotOpenTargetFile)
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
        localizationPrefs: LocalizationPreferences,
        recurringPrefs: RecurringBillPreferences,
        replaceExisting: Boolean
    ): RestoreResult {
        val s = AppStrings(Formatters.currentLanguage)
        val stream = context.contentResolver.openInputStream(uri)
            ?: throw IllegalStateException(s.cannotReadBackupFile)
        val content = stream.use { input ->
            BufferedReader(InputStreamReader(input, StandardCharsets.UTF_8)).use { it.readText() }
        }

        val root = JSONObject(content)
        val txArray = root.optJSONArray("transactions")
            ?: throw IllegalArgumentException(s.invalidBackupFormat)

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
                        categoryBudgets = catBudgets,
                        isCustomCycle = bObj.optBoolean("isCustomCycle", false),
                        customStartDay = bObj.optInt(
                            "customStartDay",
                            BudgetPreferences.DEFAULT_CUSTOM_START_DAY
                        )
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
                        categoryBudgets = mergedCat,
                        isCustomCycle = current.isCustomCycle,
                        customStartDay = current.customStartDay
                    )
                )
            }
            restoredSettings = true
        }

        root.optJSONArray("recurringBills")?.let { arr ->
            val imported = mutableListOf<RecurringBill>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val type = o.optString("type").trim()
                val amount = o.optLong("amountInCents", 0L)
                val cat = o.optString("category").trim()
                if ((type == TransactionEntity.TYPE_EXPENSE || type == TransactionEntity.TYPE_INCOME) &&
                    amount > 0L && cat.isNotEmpty()
                ) {
                    imported.add(
                        RecurringBill(
                            id = o.optString("id").ifBlank { UUID.randomUUID().toString() },
                            title = o.optString("title").ifBlank { cat },
                            type = type,
                            amountInCents = amount,
                            category = cat,
                            note = o.optString("note", ""),
                            frequency = RecurringFrequency.fromKey(o.optString("frequency")),
                            dayOfPeriod = o.optInt("dayOfPeriod", 1),
                            autoPost = o.optBoolean("autoPost", false),
                            enabled = o.optBoolean("enabled", true),
                            nextDueDateEpochDay = o.optLong("nextDueDateEpochDay", LocalDate.now().toEpochDay())
                        )
                    )
                }
            }
            if (replaceExisting) {
                recurringPrefs.saveAll(imported)
            } else if (imported.isNotEmpty()) {
                val existingIds = recurringPrefs.getAll().map { it.id }.toSet()
                val merged = recurringPrefs.getAll() + imported.filterNot { it.id in existingIds }
                recurringPrefs.saveAll(merged)
            }
            restoredSettings = true
        }

        if (replaceExisting && root.has("themeMode")) {
            themePrefs.setThemeMode(ThemeMode.fromKey(root.optString("themeMode")))
            restoredSettings = true
        }
        if (replaceExisting && root.has("language")) {
            localizationPrefs.setLanguage(AppLanguage.fromKey(root.optString("language")))
            restoredSettings = true
        }
        if (replaceExisting && root.has("currency")) {
            localizationPrefs.setCurrency(AppCurrency.fromCode(root.optString("currency")))
            restoredSettings = true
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
        val s = AppStrings(Formatters.currentLanguage)
        val currency = Formatters.currentCurrency
        val transactions = dao.getAllTransactionsOnce()
        val stream = context.contentResolver.openOutputStream(uri)
            ?: throw IllegalStateException(s.cannotOpenTargetFile)
        stream.use { out ->
            out.write(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()))
            OutputStreamWriter(out, StandardCharsets.UTF_8).use { writer ->
                writer.appendLine(s.csvHeader(currency.code))
                transactions.forEach { tx ->
                    val timeStr = Formatters.formatDateTime(tx.timestamp)
                    val typeStr = if (tx.isExpense) s.expense else s.income
                    val categoryStr = s.categoryDisplayName(tx.category)
                    val amountStr = if (currency.decimals == 0 && tx.amountInCents % 100L == 0L) {
                        (tx.amountInCents / 100L).toString()
                    } else {
                        String.format(Locale.US, "%.2f", tx.amountInCents / 100.0)
                    }
                    writer.appendLine(
                        listOf(
                            csvEscape(timeStr),
                            csvEscape(typeStr),
                            csvEscape(categoryStr),
                            amountStr,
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
