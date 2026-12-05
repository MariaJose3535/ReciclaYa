package com.example.reciclaya.data.model

data class Valoracion(
    val id: String = "",
    val usuarioId: String = "",
    val estrellas: Int = 5,
    val comentario: String = "",
    val fecha: Long = System.currentTimeMillis()
)
