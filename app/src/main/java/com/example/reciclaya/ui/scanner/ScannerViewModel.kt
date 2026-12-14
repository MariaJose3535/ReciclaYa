package com.example.reciclaya.ui.scanner

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.reciclaya.data.repository.DashboardRepository
import kotlin.random.Random

class ScannerViewModel(
    application: Application,
    private val repository: DashboardRepository = DashboardRepository()
) : AndroidViewModel(application) {

    private val context = application.applicationContext

    private val _stepState = MutableLiveData<Int>(1) // 1: Visor, 2: Detalle, 3: Éxito
    val stepState: LiveData<Int> get() = _stepState

    private val _detectedCodeState = MutableLiveData<String>("345656")
    val detectedCodeState: LiveData<String> get() = _detectedCodeState

    private val _productNameState = MutableLiveData<String>("Producto escaneado")
    val productNameState: LiveData<String> get() = _productNameState

    private val _productWeightState = MutableLiveData<Double>(0.030)
    val productWeightState: LiveData<Double> get() = _productWeightState

    private val _selectedMaterialState = MutableLiveData<String>("Plástico")
    val selectedMaterialState: LiveData<String> get() = _selectedMaterialState

    private val _pointsPreviewState = MutableLiveData<Int>(10)
    val pointsPreviewState: LiveData<Int> get() = _pointsPreviewState

    private val _co2PreviewState = MutableLiveData<Double>(0.075)
    val co2PreviewState: LiveData<Double> get() = _co2PreviewState

    private val _errorMessageState = MutableLiveData<String?>()
    val errorMessageState: LiveData<String?> get() = _errorMessageState

    fun onSimulateCameraScan() {
        val items = BarcodeCatalog.catalog
        val chosen = items[Random.nextInt(items.size)]
        onBarcodeScanned(chosen.code, chosen.name)
    }

    fun onManualCodeEntered(code: String) {
        val found = BarcodeCatalog.findByCode(code)
        val name = found?.name ?: "Producto escaneado"
        onBarcodeScanned(code, name)
    }

    fun onBarcodeScanned(code: String, name: String) {
        val codeShow = if (code.isBlank()) "7501055361326" else code
        _detectedCodeState.value = codeShow
        _productNameState.value = name

        val item = BarcodeCatalog.findByCode(codeShow)
        _productWeightState.value = item?.defaultWeightKg ?: 0.030
        _selectedMaterialState.value = item?.material ?: "Plástico"

        recalcularMétricas()
        _stepState.value = 2
    }

    fun selectMaterial(material: String) {
        _selectedMaterialState.value = material
        recalcularMétricas()
    }

    fun updateWeight(weight: Double) {
        _productWeightState.value = weight
        recalcularMétricas()
    }

    fun updateName(name: String) {
        _productNameState.value = name
    }

    private fun recalcularMétricas() {
        val mat = _selectedMaterialState.value ?: "Plástico"
        val weight = _productWeightState.value ?: 0.0

        val basePuntos = when (mat) {
            "Metal" -> 15
            "Plástico" -> 10
            "Vidrio" -> 12
            "Papel" -> 8
            "Cartón" -> 7
            "Electrónico" -> 50
            "Orgánico" -> 10
            else -> 10
        }

        val puntos = (basePuntos * (weight / 0.030).coerceAtLeast(0.1)).toInt().coerceAtLeast(1)
        val co2 = String.format(java.util.Locale.US, "%.3f", weight * 2.5).toDouble()

        _pointsPreviewState.value = puntos
        _co2PreviewState.value = co2
    }

    fun registerProduct() {
        val name = _productNameState.value ?: "Producto escaneado"
        val mat = _selectedMaterialState.value ?: "Plástico"
        val puntos = _pointsPreviewState.value ?: 10

        repository.agregarProductoEscaneado(name, mat, puntos) { success, error ->
            if (success) {
                actualizarProgresoRetosLocal(mat)
                _stepState.value = 3
            } else {
                _errorMessageState.value = error ?: "Error al registrar producto"
            }
        }
    }

    private fun actualizarProgresoRetosLocal(material: String) {
        val prefs = context.getSharedPreferences("reciclaya_prefs", Context.MODE_PRIVATE)

        val normMaterial = material.lowercase()
            .replace("á", "a")
            .replace("é", "e")
            .replace("í", "i")
            .replace("ó", "o")
            .replace("ú", "u")

        val totalScans = prefs.getInt("challenge_progress_3", 0)
        prefs.edit().putInt("challenge_progress_3", (totalScans + 1).coerceAtMost(10)).apply()

        when {
            normMaterial.contains("plast") || normMaterial.contains("plastic") -> {
                val count = prefs.getInt("challenge_progress_1", 0)
                prefs.edit().putInt("challenge_progress_1", (count + 1).coerceAtMost(5)).apply()
            }
            normMaterial.contains("vidrio") || normMaterial.contains("cristal") || normMaterial.contains("glass") -> {
                val count = prefs.getInt("challenge_progress_4", 0)
                prefs.edit().putInt("challenge_progress_4", (count + 1).coerceAtMost(4)).apply()
            }
            normMaterial.contains("elect") || normMaterial.contains("aparato") || normMaterial.contains("electronic") -> {
                val count = prefs.getInt("challenge_progress_5", 0)
                prefs.edit().putInt("challenge_progress_5", (count + 1).coerceAtMost(1)).apply()
            }
            normMaterial.contains("organ") || normMaterial.contains("compost") || normMaterial.contains("organic") -> {
                val count = prefs.getInt("challenge_progress_2", 0)
                prefs.edit().putInt("challenge_progress_2", (count + 1).coerceAtMost(3)).apply()
            }
        }
    }

    fun resetToStep1() {
        _stepState.value = 1
    }
}

class ScannerViewModelFactory(private val application: Application) : ViewModelProvider.AndroidViewModelFactory(application) {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ScannerViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return ScannerViewModel(application) as T
        }
        return super.create(modelClass)
    }
}
