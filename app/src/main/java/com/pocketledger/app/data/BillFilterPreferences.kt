package com.pocketledger.app.data

import android.content.Context
import com.pocketledger.app.ocr.BillFilterConfig
import org.json.JSONArray

class BillFilterPreferences(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    fun getConfig(): BillFilterConfig {
        val rawKeywords = prefs.getString(KEY_CUSTOM_KEYWORDS, null)
        val keywords = if (!rawKeywords.isNullOrBlank()) {
            runCatching {
                val arr = JSONArray(rawKeywords)
                val list = mutableListOf<String>()
                for (i in 0 until arr.length()) {
                    val kw = arr.optString(i).trim()
                    if (kw.isNotEmpty() && kw !in list) list.add(kw)
                }
                list
            }.getOrDefault(emptyList())
        } else {
            emptyList()
        }

        return BillFilterConfig(
            filterBankCardTransfer = prefs.getBoolean(KEY_BANK_CARD, true),
            filterWalletMutualTransfer = prefs.getBoolean(KEY_WALLET_MUTUAL, true),
            filterHuabeiAndCreditRepay = prefs.getBoolean(KEY_HUABEI_CREDIT, true),
            filterClosedOrFailed = prefs.getBoolean(KEY_CLOSED_FAILED, true),
            customKeywords = keywords
        )
    }

    fun saveConfig(config: BillFilterConfig) {
        val cleanKeywords = config.customKeywords
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
        val arr = JSONArray()
        cleanKeywords.forEach { arr.put(it) }

        prefs.edit()
            .putBoolean(KEY_BANK_CARD, config.filterBankCardTransfer)
            .putBoolean(KEY_WALLET_MUTUAL, config.filterWalletMutualTransfer)
            .putBoolean(KEY_HUABEI_CREDIT, config.filterHuabeiAndCreditRepay)
            .putBoolean(KEY_CLOSED_FAILED, config.filterClosedOrFailed)
            .putString(KEY_CUSTOM_KEYWORDS, arr.toString())
            .apply()
    }

    fun resetDefaults(): BillFilterConfig {
        val defaults = BillFilterConfig()
        saveConfig(defaults)
        return defaults
    }

    companion object {
        private const val PREFS_NAME = "pocket_ledger_bill_filter_prefs"
        private const val KEY_BANK_CARD = "filter_bank_card_transfer"
        private const val KEY_WALLET_MUTUAL = "filter_wallet_mutual_transfer"
        private const val KEY_HUABEI_CREDIT = "filter_huabei_credit_repay"
        private const val KEY_CLOSED_FAILED = "filter_closed_failed"
        private const val KEY_CUSTOM_KEYWORDS = "custom_filter_keywords_json"
    }
}
