package com.pocketledger.app.data

data class CategoryTotal(
    val category: String,
    val totalCents: Long,
    val count: Int = 0
)
