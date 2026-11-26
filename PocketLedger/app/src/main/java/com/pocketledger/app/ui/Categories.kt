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

object Categories {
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
        "其他" to Icons.Filled.MoreHoriz
    )

    fun iconFor(category: String, type: String): ImageVector {
        val primaryMap = if (type == TransactionEntity.TYPE_EXPENSE) expenseIconMap else incomeIconMap
        return primaryMap[category]
            ?: expenseIconMap[category]
            ?: incomeIconMap[category]
            ?: Icons.Filled.Category
    }
}
