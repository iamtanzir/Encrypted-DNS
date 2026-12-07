package com.encrypteddns.app.data.entities

data class MonthlyStat(
    val month: String,
    val total: Int,
    val blocked: Int
)
