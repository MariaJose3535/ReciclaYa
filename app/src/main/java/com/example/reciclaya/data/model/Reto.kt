package com.example.reciclaya.data.model

data class Reto(
    val id: String,
    val titulo: String,
    val descripcion: String,
    val icono: String,
    val puntos: Int,
    val progresoActual: Int,
    val progresoTotal: Int,
    val reclamado: Boolean = false
) {
    val porcentaje: Int
        get() = if (progresoTotal > 0) ((progresoActual.toFloat() / progresoTotal) * 100).toInt().coerceIn(0, 100) else 0

    val completado: Boolean
        get() = progresoActual >= progresoTotal
}
