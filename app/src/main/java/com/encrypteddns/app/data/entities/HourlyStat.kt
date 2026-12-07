package com.encrypteddns.app.data.entities

data class HourlyStat(
    val hour: Long,
    val total: Int,
    val blocked: Int
)