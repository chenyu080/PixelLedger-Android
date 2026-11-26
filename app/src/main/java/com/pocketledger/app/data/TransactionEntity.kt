package com.pocketledger.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val type: String,          // TYPE_EXPENSE 或 TYPE_INCOME
    val amountInCents: Long,   // 金额（单位：分），避免浮点精度问题
    val category: String,      // 支出/收入原因分类
    val note: String = "",     // 详细备注（可选）
    val timestamp: Long        // 记录时间（毫秒时间戳）
) {
    companion object {
        const val TYPE_EXPENSE = "EXPENSE"
        const val TYPE_INCOME = "INCOME"
    }

    val isExpense: Boolean
        get() = type == TYPE_EXPENSE
}
