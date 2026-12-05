package com.example.reciclaya.data.repository

import com.example.reciclaya.data.model.CentroReciclaje
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class MapPointsRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {

    fun getCentrosReciclaje(): Flow<Result<List<CentroReciclaje>>> = callbackFlow {
        val listener: ListenerRegistration = db.collection("centrosReciclaje")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(Result.failure(error))
                    return@addSnapshotListener
                }

                val list = mutableListOf<CentroReciclaje>()
                if (snapshot != null) {
                    for (doc in snapshot.documents) {
                        @Suppress("UNCHECKED_CAST")
                        val item = CentroReciclaje(
                            id = doc.id,
                            nombre = doc.getString("nombre") ?: "",
                            direccion = doc.getString("direccion") ?: "",
                            latitud = doc.getDouble("latitud") ?: 21.8853,
                            longitud = doc.getDouble("longitud") ?: -102.2916,
                            kmDistancia = doc.getDouble("kmDistancia") ?: 1.0,
                            estado = doc.getString("estado") ?: "Abierto",
                            telefono = doc.getString("telefono") ?: "449 123 4567",
                            horario = doc.getString("horario") ?: "Lun - Sáb: 08:00 - 18:00 hrs",
                            materialesAceptados = (doc.get("materialesAceptados") as? List<String>)
                                ?: listOf("Plástico", "Metal", "Papel", "Vidrio", "Cartón")
                        )
                        list.add(item)
                    }
                }

                if (list.isEmpty()) {
                    sembrarCentrosDemostracionAgs()
                }

                trySend(Result.success(list))
            }

        awaitClose { listener.remove() }
    }

    private fun sembrarCentrosDemostracionAgs() {
        val centrosDemo = listOf(
            CentroReciclaje(
                nombre = "Centro de Reciclaje Norte Ags",
                direccion = "Av. Convención de 1914 Nte 402, Ags.",
                latitud = 21.9020,
                longitud = -102.2850,
                kmDistancia = 2.5,
                estado = "Abierto",
                telefono = "449 912 3456",
                horario = "Lun - Vie: 08:00 - 17:00 hrs",
                materialesAceptados = listOf("Plástico", "Metal", "Papel", "Vidrio")
            ),
            CentroReciclaje(
                nombre = "EcoPunto Alameda Aguascalientes",
                direccion = "Blvd. Alameda 305, Barrio de la Purísima",
                latitud = 21.8790,
                longitud = -102.2680,
                kmDistancia = 1.8,
                estado = "Abierto",
                telefono = "449 915 7890",
                horario = "Lun - Dom: 09:00 - 18:00 hrs",
                materialesAceptados = listOf("Plástico", "Vidrio", "Cartón", "Envases")
            ),
            CentroReciclaje(
                nombre = "Centro de Acopio Sur Ags",
                direccion = "Av. Aguascalientes Sur 1500, Ags.",
                latitud = 21.8550,
                longitud = -102.3020,
                kmDistancia = 4.1,
                estado = "Abierto",
                telefono = "449 976 1122",
                horario = "Mar - Sáb: 10:00 - 16:00 hrs",
                materialesAceptados = listOf("Papel", "Cartón", "Electrónicos")
            ),
            CentroReciclaje(
                nombre = "Punto Limpio Centro Histórico",
                direccion = "Plaza de la Patria s/n, Zona Centro",
                latitud = 21.8823,
                longitud = -102.2945,
                kmDistancia = 0.8,
                estado = "Abierto",
                telefono = "449 910 0000",
                horario = "Lun - Dom: 08:00 - 20:00 hrs",
                materialesAceptados = listOf("Plástico", "Metal", "Vidrio", "Envases")
            ),
            CentroReciclaje(
                nombre = "Recicladora del Valle Aguascalientes",
                direccion = "Carretera San Luis Potosí Km 4, Ags.",
                latitud = 21.8920,
                longitud = -102.2450,
                kmDistancia = 5.3,
                estado = "Cerrado",
                telefono = "449 988 5544",
                horario = "Lun - Sáb: 09:00 - 17:30 hrs",
                materialesAceptados = listOf("Plástico", "Metal", "Papel", "Vidrio", "Cartón", "Electrónicos", "Envases")
            )
        )

        for (c in centrosDemo) {
            val docRef = db.collection("centrosReciclaje").document()
            val map = hashMapOf(
                "id" to docRef.id,
                "nombre" to c.nombre,
                "direccion" to c.direccion,
                "latitud" to c.latitud,
                "longitud" to c.longitud,
                "kmDistancia" to c.kmDistancia,
                "estado" to c.estado,
                "telefono" to c.telefono,
                "horario" to c.horario,
                "materialesAceptados" to c.materialesAceptados
            )
            docRef.set(map)
        }
    }
}
