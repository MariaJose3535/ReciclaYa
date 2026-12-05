package com.example.reciclaya.data.model

data class CentroReciclaje(
    val id: String = "",
    val nombre: String = "",
    val direccion: String = "",
    val latitud: Double = 19.4326,
    val longitud: Double = -99.1332,
    val kmDistancia: Double = 1.0,
    val estado: String = "Abierto", // Abierto / Cerrado
    val telefono: String = "55 1234 5678",
    val horario: String = "Lun - Sáb: 08:00 - 18:00 hrs",
    val materialesAceptados: List<String> = listOf("Plástico", "Metal", "Papel", "Vidrio", "Cartón")
)
