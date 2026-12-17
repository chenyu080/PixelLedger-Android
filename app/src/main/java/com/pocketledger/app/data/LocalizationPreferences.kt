package com.pocketledger.app.data

import android.content.Context
import java.util.Locale

enum class ResolvedLanguage {
    ZH_CN,
    ZH_TW,
    EN,
    JA
}

enum class AppLanguage(val key: String, val nativeLabel: String) {
    SYSTEM("SYSTEM", "Follow System"),
    ZH_CN("ZH_CN", "简体中文"),
    ZH_TW("ZH_TW", "繁體中文"),
    EN("EN", "English"),
    JA("JA", "日本語");

    fun resolve(locale: Locale = Locale.getDefault()): ResolvedLanguage {
        return when (this) {
            ZH_CN -> ResolvedLanguage.ZH_CN
            ZH_TW -> ResolvedLanguage.ZH_TW
            EN -> ResolvedLanguage.EN
            JA -> ResolvedLanguage.JA
            SYSTEM -> {
                val lang = locale.language.lowercase(Locale.ROOT)
                val country = locale.country.uppercase(Locale.ROOT)
                val script = locale.script.lowercase(Locale.ROOT)
                when {
                    lang == "zh" && (country in setOf("TW", "HK", "MO") || script == "hant") ->
                        ResolvedLanguage.ZH_TW
                    lang == "zh" -> ResolvedLanguage.ZH_CN
                    lang == "ja" -> ResolvedLanguage.JA
                    else -> ResolvedLanguage.EN
                }
            }
        }
    }

    companion object {
        fun fromKey(key: String?): AppLanguage {
            return entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: SYSTEM
        }
    }
}

enum class AppCurrency(
    val code: String,
    val symbol: String,
    val decimals: Int,
    val nameZhCn: String,
    val nameZhTw: String,
    val nameEn: String,
    val nameJa: String
) {
    CNY("CNY", "¥", 2, "人民币", "人民幣", "Chinese Yuan", "人民元"),
    USD("USD", "$", 2, "美元", "美元", "US Dollar", "米ドル"),
    EUR("EUR", "€", 2, "欧元", "歐元", "Euro", "ユーロ"),
    GBP("GBP", "£", 2, "英镑", "英鎊", "British Pound", "英ポンド"),
    JPY("JPY", "JP¥", 0, "日元", "日圓", "Japanese Yen", "日本円"),
    HKD("HKD", "HK$", 2, "港币", "港幣", "Hong Kong Dollar", "香港ドル"),
    TWD("TWD", "NT$", 2, "新台币", "新台幣", "New Taiwan Dollar", "台湾ドル"),
    KRW("KRW", "₩", 0, "韩元", "韓元", "South Korean Won", "韓国ウォン"),
    SGD("SGD", "S$", 2, "新加坡元", "新加坡幣", "Singapore Dollar", "シンガポールドル"),
    AUD("AUD", "A$", 2, "澳元", "澳幣", "Australian Dollar", "豪ドル"),
    CAD("CAD", "C$", 2, "加元", "加幣", "Canadian Dollar", "カナダドル"),
    CHF("CHF", "CHF ", 2, "瑞士法郎", "瑞士法郎", "Swiss Franc", "スイスフラン");

    fun displayName(lang: ResolvedLanguage): String {
        return when (lang) {
            ResolvedLanguage.ZH_CN -> nameZhCn
            ResolvedLanguage.ZH_TW -> nameZhTw
            ResolvedLanguage.EN -> nameEn
            ResolvedLanguage.JA -> nameJa
        }
    }

    companion object {
        fun fromCode(code: String?): AppCurrency {
            return entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: CNY
        }
    }
}

class LocalizationPreferences(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    fun getLanguage(): AppLanguage {
        return AppLanguage.fromKey(prefs.getString(KEY_APP_LANGUAGE, AppLanguage.SYSTEM.key))
    }

    fun setLanguage(language: AppLanguage) {
        prefs.edit().putString(KEY_APP_LANGUAGE, language.key).apply()
    }

    fun getCurrency(): AppCurrency {
        return AppCurrency.fromCode(prefs.getString(KEY_APP_CURRENCY, AppCurrency.CNY.code))
    }

    fun setCurrency(currency: AppCurrency) {
        prefs.edit().putString(KEY_APP_CURRENCY, currency.code).apply()
    }

    companion object {
        private const val PREFS_NAME = "pocket_ledger_app_prefs"
        private const val KEY_APP_LANGUAGE = "app_language"
        private const val KEY_APP_CURRENCY = "app_currency"
    }
}
