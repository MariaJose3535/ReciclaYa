package com.example.reciclaya.data.repository

import com.example.reciclaya.data.model.EcoPuntos
import com.example.reciclaya.data.model.ProductoEscaneado
import com.example.reciclaya.data.model.ProductoReutilizado
import com.example.reciclaya.data.model.User
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class DashboardRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {

    fun getCurrentUserId(): String? = auth.currentUser?.uid

    fun getUserProfile(): Flow<Result<User>> = callbackFlow {
        val uid = getCurrentUserId()
        if (uid == null) {
            trySend(Result.failure(Exception("Usuario no autenticado")))
            close()
            return@callbackFlow
        }

        val listener: ListenerRegistration = db.collection("usuarios").document(uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(Result.failure(error))
                    return@addSnapshotListener
                }

                if (snapshot != null && snapshot.exists()) {
                    val user = User(
                        id = snapshot.id,
                        nombre = snapshot.getString("nombre") ?: auth.currentUser?.displayName ?: "Usuario",
                        correo = snapshot.getString("correo") ?: auth.currentUser?.email ?: "",
                        fechaRegistro = snapshot.getLong("fechaRegistro") ?: System.currentTimeMillis()
                    )
                    trySend(Result.success(user))
                } else {
                    // Fallback con datos de Auth si el doc no existe aún
                    val fallbackUser = User(
                        id = uid,
                        nombre = auth.currentUser?.displayName ?: "Usuario ReciclaYa",
                        correo = auth.currentUser?.email ?: ""
                    )
                    trySend(Result.success(fallbackUser))
                }
            }

        awaitClose { listener.remove() }
    }

    fun getEcoPuntos(): Flow<Result<EcoPuntos>> = callbackFlow {
        val uid = getCurrentUserId()
        if (uid == null) {
            trySend(Result.failure(Exception("Usuario no autenticado")))
            close()
            return@callbackFlow
        }

        val listener = db.collection("ecoPuntos").document(uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(Result.failure(error))
                    return@addSnapshotListener
                }

                if (snapshot != null && snapshot.exists()) {
                    val eco = EcoPuntos(
                        usuarioId = uid,
                        puntosTotales = snapshot.getLong("puntosTotales")?.toInt() ?: 0,
                        nivel = snapshot.getString("nivel") ?: calcularNivel(snapshot.getLong("puntosTotales")?.toInt() ?: 0),
                        kgReciclados = snapshot.getDouble("kgReciclados") ?: 0.0,
                        co2Evitado = snapshot.getDouble("co2Evitado") ?: 0.0,
                        itemsReciclados = snapshot.getLong("itemsReciclados")?.toInt() ?: 0
                    )
                    trySend(Result.success(eco))
                } else {
                    // Si no existe ecoPuntos en Firestore, emitimos valores base e inicializamos
                    val baseEco = EcoPuntos(usuarioId = uid)
                    trySend(Result.success(baseEco))
                    recalcularYGuardarEcoPuntos(uid)
                }
            }

        awaitClose { listener.remove() }
    }

    fun getProductosEscaneados(): Flow<Result<List<ProductoEscaneado>>> = callbackFlow {
        val uid = getCurrentUserId()
        if (uid == null) {
            trySend(Result.failure(Exception("Usuario no autenticado")))
            close()
            return@callbackFlow
        }

        val listener = db.collection("productosEscaneados")
            .whereEqualTo("usuarioId", uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(Result.failure(error))
                    return@addSnapshotListener
                }

                val list = mutableListOf<ProductoEscaneado>()
                if (snapshot != null) {
                    for (doc in snapshot.documents) {
                        val item = ProductoEscaneado(
                            id = doc.id,
                            usuarioId = doc.getString("usuarioId") ?: uid,
                            nombreProducto = doc.getString("nombreProducto") ?: "",
                            material = doc.getString("material") ?: "Plástico",
                            puntos = doc.getLong("puntos")?.toInt() ?: 10,
                            fechaEscaneo = doc.getLong("fechaEscaneo") ?: System.currentTimeMillis(),
                            imagen = doc.getString("imagen") ?: ""
                        )
                        list.add(item)
                    }
                    // Ordenar por fecha descendente
                    list.sortByDescending { it.fechaEscaneo }
                }

                if (list.isEmpty()) {
                    // Sembrar datos de demostración si es primera vez para dar excelente UX como en la imagen
                    sembrarDatosDemostracionSiVacio(uid)
                }

                trySend(Result.success(list))
                recalcularYGuardarEcoPuntos(uid)
            }

        awaitClose { listener.remove() }
    }

    fun getProductosReutilizados(): Flow<Result<List<ProductoReutilizado>>> = callbackFlow {
        val uid = getCurrentUserId()
        if (uid == null) {
            trySend(Result.failure(Exception("Usuario no autenticado")))
            close()
            return@callbackFlow
        }

        val listener = db.collection("productosReutilizados")
            .whereEqualTo("usuarioId", uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(Result.failure(error))
                    return@addSnapshotListener
                }

                val list = mutableListOf<ProductoReutilizado>()
                if (snapshot != null) {
                    for (doc in snapshot.documents) {
                        val item = ProductoReutilizado(
                            id = doc.id,
                            usuarioId = doc.getString("usuarioId") ?: uid,
                            productoOriginal = doc.getString("productoOriginal") ?: "",
                            reutilizacion = doc.getString("reutilizacion") ?: "",
                            puntos = doc.getLong("puntos")?.toInt() ?: 15,
                            fecha = doc.getLong("fecha") ?: System.currentTimeMillis()
                        )
                        list.add(item)
                    }
                    list.sortByDescending { it.fecha }
                }

                trySend(Result.success(list))
            }

        awaitClose { listener.remove() }
    }

    fun agregarProductoEscaneado(
        nombre: String,
        material: String,
        puntos: Int = 10,
        onResult: (Boolean, String?) -> Unit
    ) {
        val uid = getCurrentUserId()
        if (uid == null) {
            onResult(false, "Usuario no autenticado")
            return
        }

        val docRef = db.collection("productosEscaneados").document()
        val itemMap = hashMapOf(
            "id" to docRef.id,
            "usuarioId" to uid,
            "nombreProducto" to nombre,
            "material" to material,
            "puntos" to puntos,
            "fechaEscaneo" to System.currentTimeMillis(),
            "imagen" to ""
        )

        docRef.set(itemMap)
            .addOnSuccessListener {
                recalcularYGuardarEcoPuntos(uid)
                onResult(true, null)
            }
            .addOnFailureListener { e ->
                onResult(false, e.localizedMessage)
            }
    }

    fun agregarProductoReutilizado(
        productoOriginal: String,
        reutilizacion: String,
        puntos: Int = 15,
        onResult: (Boolean, String?) -> Unit
    ) {
        val uid = getCurrentUserId()
        if (uid == null) {
            onResult(false, "Usuario no autenticado")
            return
        }

        val docRef = db.collection("productosReutilizados").document()
        val itemMap = hashMapOf(
            "id" to docRef.id,
            "usuarioId" to uid,
            "productoOriginal" to productoOriginal,
            "reutilizacion" to reutilizacion,
            "puntos" to puntos,
            "fecha" to System.currentTimeMillis()
        )

        docRef.set(itemMap)
            .addOnSuccessListener {
                recalcularYGuardarEcoPuntos(uid)
                onResult(true, null)
            }
            .addOnFailureListener { e ->
                onResult(false, e.localizedMessage)
            }
    }

    private fun recalcularYGuardarEcoPuntos(uid: String) {
        db.collection("productosEscaneados")
            .whereEqualTo("usuarioId", uid)
            .get()
            .addOnSuccessListener { escaneadosSnap ->
                db.collection("productosReutilizados")
                    .whereEqualTo("usuarioId", uid)
                    .get()
                    .addOnSuccessListener { reutilizadosSnap ->
                        var totalPuntos = 0
                        val totalItems = escaneadosSnap.size() + reutilizadosSnap.size()

                        for (doc in escaneadosSnap.documents) {
                            totalPuntos += (doc.getLong("puntos")?.toInt() ?: 10)
                        }
                        for (doc in reutilizadosSnap.documents) {
                            totalPuntos += (doc.getLong("puntos")?.toInt() ?: 15)
                        }

                        // Estimaciones de reciclaje (aprox 0.141kg por item, 0.199kg CO2 evitado por item)
                        val kgReciclados = (totalItems * 0.141).let { String.format(java.util.Locale.US, "%.2f", it).toDouble() }
                        val co2Evitado = (totalItems * 0.199).let { String.format(java.util.Locale.US, "%.2f", it).toDouble() }
                        val nivel = calcularNivel(totalPuntos)

                        val ecoMap = hashMapOf(
                            "usuarioId" to uid,
                            "puntosTotales" to totalPuntos,
                            "nivel" to nivel,
                            "kgReciclados" to kgReciclados,
                            "co2Evitado" to co2Evitado,
                            "itemsReciclados" to totalItems
                        )

                        db.collection("ecoPuntos").document(uid).set(ecoMap)
                    }
            }
    }

    private fun sembrarDatosDemostracionSiVacio(uid: String) {
        val demoItems = listOf(
            hashMapOf(
                "usuarioId" to uid,
                "nombreProducto" to "Botella PET 600ml",
                "material" to "Plástico",
                "puntos" to 10,
                "fechaEscaneo" to System.currentTimeMillis() - 3600000,
                "imagen" to ""
            ),
            hashMapOf(
                "usuarioId" to uid,
                "nombreProducto" to "Lata de refresco",
                "material" to "Metal",
                "puntos" to 15,
                "fechaEscaneo" to System.currentTimeMillis() - 7200000,
                "imagen" to ""
            ),
            hashMapOf(
                "usuarioId" to uid,
                "nombreProducto" to "Caja de cereal",
                "material" to "Papel",
                "puntos" to 7,
                "fechaEscaneo" to System.currentTimeMillis() - 10800000,
                "imagen" to ""
            ),
            hashMapOf(
                "usuarioId" to uid,
                "nombreProducto" to "Botella PET 1L",
                "material" to "Plástico",
                "puntos" to 10,
                "fechaEscaneo" to System.currentTimeMillis() - 14400000,
                "imagen" to ""
            ),
            hashMapOf(
                "usuarioId" to uid,
                "nombreProducto" to "Lata de conservas",
                "material" to "Metal",
                "puntos" to 15,
                "fechaEscaneo" to System.currentTimeMillis() - 18000000,
                "imagen" to ""
            ),
            hashMapOf(
                "usuarioId" to uid,
                "nombreProducto" to "Periódico antiguo",
                "material" to "Papel",
                "puntos" to 8,
                "fechaEscaneo" to System.currentTimeMillis() - 21600000,
                "imagen" to ""
            )
        )

        for (item in demoItems) {
            val ref = db.collection("productosEscaneados").document()
            item["id"] = ref.id
            ref.set(item)
        }

        // Sembrar un producto reutilizado demo
        val reutilizadoRef = db.collection("productosReutilizados").document()
        val demoReutilizado = hashMapOf(
            "id" to reutilizadoRef.id,
            "usuarioId" to uid,
            "productoOriginal" to "Frasco de vidrio Nescafé",
            "reutilizacion" to "Organizador de Especias",
            "puntos" to 20,
            "fecha" to System.currentTimeMillis() - 25000000
        )
        reutilizadoRef.set(demoReutilizado)
    }

    private fun calcularNivel(puntos: Int): String {
        return when {
            puntos >= 500 -> "Oro 🏆"
            puntos >= 250 -> "Plata 🥈"
            puntos >= 100 -> "Bronce 🥉"
            puntos >= 50 -> "Brote 🌿"
            else -> "Semilla 🌱"
        }
    }

    fun logout() {
        auth.signOut()
    }
}
