package com.example.reciclaya.data.model

data class EcoPuntos(
    val usuarioId: String = "",
    val puntosTotales: Int = 0,
    val nivel: String = "Brote 🌿",
    val kgReciclados: Double = 0.0,
    val co2Evitado: Double = 0.0,
    val itemsReciclados: Int = 0
)
