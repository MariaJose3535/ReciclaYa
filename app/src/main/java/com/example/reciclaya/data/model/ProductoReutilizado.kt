package com.example.reciclaya.data.model

data class ProductoReutilizado(
    val id: String = "",
    val usuarioId: String = "",
    val productoOriginal: String = "",
    val reutilizacion: String = "",
    val puntos: Int = 15,
    val fecha: Long = System.currentTimeMillis()
)
