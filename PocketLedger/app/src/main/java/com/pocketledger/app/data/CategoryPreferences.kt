package com.pocketledger.app.data

import android.content.Context
import org.json.JSONArray

class CategoryPreferences(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    fun getExpenseCategories(): List<String> {
        return readList(KEY_EXPENSE_CATEGORIES, DEFAULT_EXPENSE_CATEGORIES)
    }

    fun getIncomeCategories(): List<String> {
        return readList(KEY_INCOME_CATEGORIES, DEFAULT_INCOME_CATEGORIES)
    }

    fun saveExpenseCategories(categories: List<String>) {
        val cleaned = sanitize(categories, DEFAULT_EXPENSE_CATEGORIES)
        writeList(KEY_EXPENSE_CATEGORIES, cleaned)
    }

    fun saveIncomeCategories(categories: List<String>) {
        val cleaned = sanitize(categories, DEFAULT_INCOME_CATEGORIES)
        writeList(KEY_INCOME_CATEGORIES, cleaned)
    }

    fun addCategory(type: String, rawName: String): Boolean {
        val name = rawName.trim()
        if (name.isEmpty()) return false
        val current = if (type == TransactionEntity.TYPE_EXPENSE) {
            getExpenseCategories().toMutableList()
        } else {
            getIncomeCategories().toMutableList()
        }
        if (current.any { it.equals(name, ignoreCase = true) }) return false
        current.add(name)
        if (type == TransactionEntity.TYPE_EXPENSE) {
            saveExpenseCategories(current)
        } else {
            saveIncomeCategories(current)
        }
        return true
    }

    fun removeCategory(type: String, name: String): Boolean {
        val current = if (type == TransactionEntity.TYPE_EXPENSE) {
            getExpenseCategories().toMutableList()
        } else {
            getIncomeCategories().toMutableList()
        }
        if (current.size <= 1) return false
        val removed = current.remove(name)
        if (!removed) return false
        if (type == TransactionEntity.TYPE_EXPENSE) {
            saveExpenseCategories(current)
        } else {
            saveIncomeCategories(current)
        }
        return true
    }

    fun resetToDefaults(type: String) {
        if (type == TransactionEntity.TYPE_EXPENSE) {
            saveExpenseCategories(DEFAULT_EXPENSE_CATEGORIES)
        } else {
            saveIncomeCategories(DEFAULT_INCOME_CATEGORIES)
        }
    }

    private fun sanitize(list: List<String>, fallback: List<String>): List<String> {
        val distinct = list.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        return if (distinct.isEmpty()) fallback else distinct
    }

    private fun readList(key: String, defaults: List<String>): List<String> {
        val raw = prefs.getString(key, null) ?: return defaults
        return try {
            val arr = JSONArray(raw)
            val result = mutableListOf<String>()
            for (i in 0 until arr.length()) {
                val value = arr.optString(i).trim()
                if (value.isNotEmpty() && value !in result) {
                    result.add(value)
                }
            }
            if (result.isEmpty()) defaults else result
        } catch (_: Exception) {
            defaults
        }
    }

    private fun writeList(key: String, list: List<String>) {
        val arr = JSONArray()
        list.forEach { arr.put(it) }
        prefs.edit().putString(key, arr.toString()).apply()
    }

    companion object {
        private const val PREFS_NAME = "pocket_ledger_category_prefs"
        private const val KEY_EXPENSE_CATEGORIES = "expense_categories_json"
        private const val KEY_INCOME_CATEGORIES = "income_categories_json"

        val DEFAULT_EXPENSE_CATEGORIES = listOf(
            "餐饮", "交通", "购物", "居住", "学习",
            "娱乐", "日用", "医疗", "社交", "其他"
        )

        val DEFAULT_INCOME_CATEGORIES = listOf(
            "生活费", "工资", "兼职", "奖学金",
            "理财", "红包", "退款", "其他"
        )
    }
}
