package com.example.reciclaya.ui.challenges

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.reciclaya.data.model.ProductoEscaneado
import com.example.reciclaya.data.model.Reto
import com.example.reciclaya.data.repository.DashboardRepository
import com.example.reciclaya.util.AppPrefs
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlin.math.min

class ChallengesViewModel(
    application: Application,
    private val repository: DashboardRepository = DashboardRepository()
) : AndroidViewModel(application) {

    private val context = application.applicationContext
    private val prefs = context.getSharedPreferences("reciclaya_prefs", Context.MODE_PRIVATE)

    private val _retosState = MutableLiveData<List<Reto>>()
    val retosState: LiveData<List<Reto>> get() = _retosState

    private val _generalProgressState = MutableLiveData<String>()
    val generalProgressState: LiveData<String> get() = _generalProgressState

    private val _claimSuccess = MutableLiveData<String?>()
    val claimSuccess: LiveData<String?> get() = _claimSuccess

    init {
        cargarRetos()
    }

    private fun getUserId(): String {
        return FirebaseAuth.getInstance().currentUser?.uid ?: "guest"
    }

    fun cargarRetos() {
        viewModelScope.launch {
            repository.getProductosEscaneados().collectLatest { result ->
                result.onSuccess { productos ->
                    calcularRetos(productos)
                }
            }
        }
    }

    private fun String.normalizeStr(): String {
        return this.lowercase()
            .replace("á", "a")
            .replace("é", "e")
            .replace("í", "i")
            .replace("ó", "o")
            .replace("ú", "u")
    }

    private fun calcularRetos(productos: List<ProductoEscaneado>) {
        val uid = getUserId()
        val timestampKey = "challenges_start_timestamp_$uid"

        var startTime = prefs.getLong(timestampKey, 0L)
        if (startTime == 0L) {
            startTime = System.currentTimeMillis()
            prefs.edit().putLong(timestampKey, startTime).apply()
        }

        val productosNuevos = productos.filter { it.fechaEscaneo >= startTime }

        val totalScanned = productosNuevos.size
        val plasticCount = productosNuevos.count { it.material.normalizeStr().contains("plast") }
        val glassCount = productosNuevos.count { it.material.normalizeStr().contains("vidrio") || it.material.normalizeStr().contains("cristal") }
        val electronicCount = productosNuevos.count { it.material.normalizeStr().contains("elect") || it.material.normalizeStr().contains("aparato") }
        val organicCount = productosNuevos.count { it.material.normalizeStr().contains("organ") || it.material.normalizeStr().contains("compost") }

        val isEnglish = AppPrefs.getLanguage(context) == "English"

        val retos = listOf(
            Reto(
                id = "1",
                titulo = if (isEnglish) "Plastic King" else "Rey del plástico",
                descripcion = if (isEnglish) "Recycle 5 PET bottles" else "Recicla 5 botellas PET",
                icono = "🧴",
                puntos = 50,
                progresoActual = min(plasticCount, 5),
                progresoTotal = 5,
                reclamado = prefs.getBoolean("challenge_claimed_${uid}_1", false)
            ),
            Reto(
                id = "2",
                titulo = if (isEnglish) "Zero Waste" else "Sin desperdicio",
                descripcion = if (isEnglish) "Organic 3 days in a row" else "Orgánico 3 días seguidos",
                icono = "🍌",
                puntos = 30,
                progresoActual = min(organicCount, 3),
                progresoTotal = 3,
                reclamado = prefs.getBoolean("challenge_claimed_${uid}_2", false)
            ),
            Reto(
                id = "3",
                titulo = if (isEnglish) "Fast Scanner" else "Escáner veloz",
                descripcion = if (isEnglish) "Scan 10 products" else "Escanea 10 productos",
                icono = "📷",
                puntos = 40,
                progresoActual = min(totalScanned, 10),
                progresoTotal = 10,
                reclamado = prefs.getBoolean("challenge_claimed_${uid}_3", false)
            ),
            Reto(
                id = "4",
                titulo = if (isEnglish) "Glass Warrior" else "Guerrero del vidrio",
                descripcion = if (isEnglish) "Recycle 4 jars" else "Recicla 4 frascos",
                icono = "🍾",
                puntos = 35,
                progresoActual = min(glassCount, 4),
                progresoTotal = 4,
                reclamado = prefs.getBoolean("challenge_claimed_${uid}_4", false)
            ),
            Reto(
                id = "5",
                titulo = if (isEnglish) "Clean Electronics" else "Electrónico limpio",
                descripcion = if (isEnglish) "Deliver 1 appliance" else "Entrega 1 aparato",
                icono = "📱",
                puntos = 100,
                progresoActual = min(electronicCount, 1),
                progresoTotal = 1,
                reclamado = prefs.getBoolean("challenge_claimed_${uid}_5", false)
            )
        )

        _retosState.value = retos
        val completedCount = retos.count { it.reclamado }
        _generalProgressState.value = "$completedCount/${retos.size} ✓"
    }

    fun reclamarRecompensa(reto: Reto) {
        val uid = getUserId()
        val claimedKey = "challenge_claimed_${uid}_${reto.id}"
        if (reto.completado && !prefs.getBoolean(claimedKey, false)) {
            prefs.edit().putBoolean(claimedKey, true).commit()
            repository.agregarProductoReutilizado("Reto: ${reto.titulo}", "Recompensa de reto semanal", reto.puntos) { _, _ -> }
            _claimSuccess.value = if (AppPrefs.getLanguage(context) == "English") "Claimed +${reto.puntos} eco-points! 🌱" else "¡Has reclamado +${reto.puntos} eco-puntos! 🌱"
            cargarRetos()
        }
    }
}

class ChallengesViewModelFactory(private val application: Application) : ViewModelProvider.AndroidViewModelFactory(application) {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ChallengesViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return ChallengesViewModel(application) as T
        }
        return super.create(modelClass)
    }
}
