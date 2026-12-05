package com.example.reciclaya.data.repository

import com.example.reciclaya.data.model.EcoPuntos
import com.example.reciclaya.data.model.User
import com.example.reciclaya.data.model.Valoracion
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class ProfileRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {

    fun getCurrentUserId(): String? = auth.currentUser?.uid

    fun getUserData(): Flow<Result<User>> = callbackFlow {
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
                        fotoPerfil = snapshot.getString("fotoPerfil") ?: "",
                        nivel = snapshot.getString("nivel") ?: "Brote 🌿",
                        puntosTotales = snapshot.getLong("puntosTotales")?.toInt() ?: 110,
                        fechaRegistro = snapshot.getLong("fechaRegistro") ?: System.currentTimeMillis()
                    )
                    trySend(Result.success(user))
                } else {
                    val fallbackUser = User(
                        id = uid,
                        nombre = auth.currentUser?.displayName ?: "Ana García",
                        correo = auth.currentUser?.email ?: "ana@ejemplo.com",
                        nivel = "Brote 🌿",
                        puntosTotales = 110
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
                        puntosTotales = snapshot.getLong("puntosTotales")?.toInt() ?: 110,
                        nivel = snapshot.getString("nivel") ?: calcularNivel(snapshot.getLong("puntosTotales")?.toInt() ?: 110),
                        kgReciclados = snapshot.getDouble("kgReciclados") ?: 1.41,
                        co2Evitado = snapshot.getDouble("co2Evitado") ?: 2.1,
                        itemsReciclados = snapshot.getLong("itemsReciclados")?.toInt() ?: 10
                    )
                    trySend(Result.success(eco))
                    actualizarNivelSiNecesario(uid, eco.puntosTotales, eco.nivel)
                } else {
                    val baseEco = EcoPuntos(
                        usuarioId = uid,
                        puntosTotales = 110,
                        nivel = "Brote 🌿",
                        kgReciclados = 1.41,
                        co2Evitado = 2.1,
                        itemsReciclados = 10
                    )
                    trySend(Result.success(baseEco))
                }
            }

        awaitClose { listener.remove() }
    }

    private fun actualizarNivelSiNecesario(uid: String, puntos: Int, nivelActual: String) {
        val nuevoNivel = calcularNivel(puntos)
        if (nuevoNivel != nivelActual) {
            db.collection("ecoPuntos").document(uid).update("nivel", nuevoNivel)
            db.collection("usuarios").document(uid).update("nivel", nuevoNivel)
        }
    }

    fun calcularNivel(puntos: Int): String {
        return when {
            puntos >= 800 -> "Planeta Verde 🌍"
            puntos >= 400 -> "Bosque 🌳"
            puntos >= 150 -> "Árbol 🌲"
            puntos >= 50 -> "Brote 🌿"
            else -> "Semilla 🌱"
        }
    }

    fun obtenerSiguienteObjetivoNivel(puntos: Int): Pair<Int, String> {
        return when {
            puntos < 50 -> Pair(50, "Brote 🌿")
            puntos < 150 -> Pair(150, "Árbol 🌲")
            puntos < 400 -> Pair(400, "Bosque 🌳")
            puntos < 800 -> Pair(800, "Planeta Verde 🌍")
            else -> Pair(1500, "Leyenda Ecológica ✨")
        }
    }

    fun guardarValoracion(estrellas: Int, comentario: String, onResult: (Boolean, String?) -> Unit) {
        val uid = getCurrentUserId() ?: "demo_user"
        val docRef = db.collection("valoraciones").document()
        val valoracion = Valoracion(
            id = docRef.id,
            usuarioId = uid,
            estrellas = estrellas,
            comentario = comentario,
            fecha = System.currentTimeMillis()
        )

        docRef.set(valoracion)
            .addOnSuccessListener { onResult(true, null) }
            .addOnFailureListener { e -> onResult(false, e.localizedMessage) }
    }

    fun logout() {
        auth.signOut()
    }
}
