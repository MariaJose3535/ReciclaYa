package com.example.reciclaya.data.model

data class MaterialStat(
    val material: String,
    val cantidad: Int,
    val porcentaje: Int,
    val colorHex: String = "#22C55E",
    val emoji: String = "♻️"
)
