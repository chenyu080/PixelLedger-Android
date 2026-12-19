package com.pocketledger.app.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.LocalMall
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Work
import androidx.compose.ui.graphics.vector.ImageVector
import com.pocketledger.app.data.TransactionEntity
import java.util.Locale

object Categories {
    const val CATEGORY_BILL_RECOGNITION = "账单识别"

    private val expenseIconMap: Map<String, ImageVector> = mapOf(
        "餐饮" to Icons.Filled.Restaurant,
        "交通" to Icons.Filled.DirectionsBus,
        "购物" to Icons.Filled.ShoppingBag,
        "居住" to Icons.Filled.Home,
        "学习" to Icons.Filled.School,
        "娱乐" to Icons.Filled.SportsEsports,
        "日用" to Icons.Filled.LocalMall,
        "医疗" to Icons.Filled.LocalHospital,
        "社交" to Icons.Filled.Group,
        CATEGORY_BILL_RECOGNITION to Icons.Filled.ReceiptLong,
        "其他" to Icons.Filled.MoreHoriz
    )

    private val incomeIconMap: Map<String, ImageVector> = mapOf(
        "生活费" to Icons.Filled.AccountBalanceWallet,
        "工资" to Icons.Filled.Work,
        "兼职" to Icons.Filled.Savings,
        "奖学金" to Icons.Filled.School,
        "理财" to Icons.Filled.TrendingUp,
        "红包" to Icons.Filled.CardGiftcard,
        "退款" to Icons.Filled.Replay,
        CATEGORY_BILL_RECOGNITION to Icons.Filled.ReceiptLong,
        "其他" to Icons.Filled.MoreHoriz
    )

    private val aliasMap: Map<String, String> = mapOf(
        "餐飲" to "餐饮", "food" to "餐饮", "dining" to "餐饮", "coffee" to "餐饮", "食費" to "餐饮",
        "transport" to "交通", "transit" to "交通", "commute" to "交通", "交通費" to "交通",
        "購物" to "购物", "shopping" to "购物", "買い物" to "购物",
        "housing" to "居住", "rent" to "居住", "住居" to "居住", "家賃" to "居住",
        "學習" to "学习", "study" to "学习", "education" to "学习", "学習" to "学习",
        "娛樂" to "娱乐", "entertainment" to "娱乐", "fun" to "娱乐", "娯楽" to "娱乐",
        "daily" to "日用", "groceries" to "日用", "日用品" to "日用",
        "醫療" to "医疗", "medical" to "医疗", "health" to "医疗", "医療" to "医疗",
        "social" to "社交", "交際費" to "社交",
        "other" to "其他", "misc" to "其他", "その他" to "其他",
        "生活費" to "生活费", "allowance" to "生活费", "仕送り" to "生活费",
        "工資" to "工资", "salary" to "工资", "paycheck" to "工资", "給与" to "工资",
        "兼職" to "兼职", "side job" to "兼职", "part-time" to "兼职", "副業" to "兼职",
        "獎學金" to "奖学金", "scholarship" to "奖学金", "奨学金" to "奖学金",
        "理財" to "理财", "investment" to "理财", "投資" to "理财",
        "紅包" to "红包", "gift" to "红包", "お祝い" to "红包",
        "refund" to "退款", "返金" to "退款",
        "帳單識別" to CATEGORY_BILL_RECOGNITION,
        "bill import" to CATEGORY_BILL_RECOGNITION,
        "bill scan" to CATEGORY_BILL_RECOGNITION,
        "明細取込" to CATEGORY_BILL_RECOGNITION
    )

    fun iconFor(category: String, type: String): ImageVector {
        val normalized = aliasMap[category.trim().lowercase(Locale.ROOT)] ?: category
        val primaryMap = if (type == TransactionEntity.TYPE_EXPENSE) expenseIconMap else incomeIconMap
        return primaryMap[normalized]
            ?: expenseIconMap[normalized]
            ?: incomeIconMap[normalized]
            ?: Icons.Filled.Category
    }
}
