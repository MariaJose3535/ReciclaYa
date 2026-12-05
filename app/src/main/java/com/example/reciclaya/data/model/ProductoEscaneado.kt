package com.example.reciclaya.data.model

data class ProductoEscaneado(
    val id: String = "",
    val usuarioId: String = "",
    val nombreProducto: String = "",
    val material: String = "Plástico", // Plástico, Metal, Papel, Vidrio, Cartón
    val puntos: Int = 10,
    val fechaEscaneo: Long = System.currentTimeMillis(),
    val imagen: String = ""
)
