package com.example.reciclaya.data.model

data class User(
    val id: String = "",
    val nombre: String = "",
    val correo: String = "",
    val fotoPerfil: String = "",
    val nivel: String = "Brote 🌿",
    val puntosTotales: Int = 0,
    val fechaRegistro: Long = System.currentTimeMillis()
)
