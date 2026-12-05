package com.example.reciclaya.ui.dashboard

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.reciclaya.data.model.EcoPuntos
import com.example.reciclaya.data.model.MaterialStat
import com.example.reciclaya.data.model.ProductoEscaneado
import com.example.reciclaya.data.model.ProductoReutilizado
import com.example.reciclaya.data.model.User
import com.example.reciclaya.data.repository.DashboardRepository
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class DashboardViewModel(
    private val repository: DashboardRepository = DashboardRepository()
) : ViewModel() {

    private val _userState = MutableLiveData<User>()
    val userState: LiveData<User> get() = _userState

    private val _ecoPuntosState = MutableLiveData<EcoPuntos>()
    val ecoPuntosState: LiveData<EcoPuntos> get() = _ecoPuntosState

    private val _productosEscaneadosState = MutableLiveData<List<ProductoEscaneado>>()
    val productosEscaneadosState: LiveData<List<ProductoEscaneado>> get() = _productosEscaneadosState

    private val _productosReutilizadosState = MutableLiveData<List<ProductoReutilizado>>()
    val productosReutilizadosState: LiveData<List<ProductoReutilizado>> get() = _productosReutilizadosState

    private val _materialStatsState = MutableLiveData<List<MaterialStat>>()
    val materialStatsState: LiveData<List<MaterialStat>> get() = _materialStatsState

    private val _isLoading = MutableLiveData<Boolean>(true)
    val isLoading: LiveData<Boolean> get() = _isLoading

    private val _errorMessage = MutableLiveData<String?>()
    val errorMessage: LiveData<String?> get() = _errorMessage

    init {
        cargarDatos()
    }

    fun cargarDatos() {
        viewModelScope.launch {
            _isLoading.value = true

            launch {
                repository.getUserProfile().collectLatest { result ->
                    result.onSuccess { _userState.value = it }
                        .onFailure { _errorMessage.value = "Error al cargar usuario: ${it.localizedMessage}" }
                }
            }

            launch {
                repository.getEcoPuntos().collectLatest { result ->
                    result.onSuccess { _ecoPuntosState.value = it }
                        .onFailure { _errorMessage.value = "Error al cargar Eco-Puntos: ${it.localizedMessage}" }
                }
            }

            launch {
                repository.getProductosEscaneados().collectLatest { result ->
                    _isLoading.value = false
                    result.onSuccess { list ->
                        _productosEscaneadosState.value = list
                        calcularMaterialStats(list)
                    }.onFailure {
                        _errorMessage.value = "Error al cargar escaneos: ${it.localizedMessage}"
                    }
                }
            }

            launch {
                repository.getProductosReutilizados().collectLatest { result ->
                    result.onSuccess { _productosReutilizadosState.value = it }
                        .onFailure { _errorMessage.value = "Error al cargar reutilizaciones: ${it.localizedMessage}" }
                }
            }
        }
    }

    private fun calcularMaterialStats(productos: List<ProductoEscaneado>) {
        val countMap = mutableMapOf(
            "Plástico" to 0,
            "Metal" to 0,
            "Papel" to 0,
            "Vidrio" to 0,
            "Cartón" to 0
        )

        for (p in productos) {
            val key = when {
                p.material.contains("plast", ignoreCase = true) || p.material.contains("plást", ignoreCase = true) -> "Plástico"
                p.material.contains("metal", ignoreCase = true) || p.material.contains("alumin", ignoreCase = true) || p.material.contains("lata", ignoreCase = true) -> "Metal"
                p.material.contains("papel", ignoreCase = true) -> "Papel"
                p.material.contains("vidrio", ignoreCase = true) || p.material.contains("cristal", ignoreCase = true) -> "Vidrio"
                p.material.contains("cart", ignoreCase = true) -> "Cartón"
                else -> "Plástico"
            }
            countMap[key] = (countMap[key] ?: 0) + 1
        }

        val total = productos.size.coerceAtLeast(1)

        val emojis = mapOf(
            "Plástico" to "🧴",
            "Metal" to "🥫",
            "Papel" to "📦",
            "Vidrio" to "🍾",
            "Cartón" to "📄"
        )

        val colors = mapOf(
            "Plástico" to "#22C55E",
            "Metal" to "#EF4444",
            "Papel" to "#F59E0B",
            "Vidrio" to "#3B82F6",
            "Cartón" to "#8B5CF6"
        )

        val statsList = countMap.map { (mat, count) ->
            val percentage = if (total > 0) (count * 100) / total else 0
            MaterialStat(
                material = mat,
                cantidad = count,
                porcentaje = percentage,
                colorHex = colors[mat] ?: "#22C55E",
                emoji = emojis[mat] ?: "♻️"
            )
        }

        _materialStatsState.value = statsList
    }

    fun agregarProductoEscaneado(nombre: String, material: String, puntos: Int, onResult: (Boolean, String?) -> Unit) {
        _isLoading.value = true
        repository.agregarProductoEscaneado(nombre, material, puntos) { success, error ->
            _isLoading.value = false
            onResult(success, error)
        }
    }

    fun agregarProductoReutilizado(productoOriginal: String, reutilizacion: String, puntos: Int, onResult: (Boolean, String?) -> Unit) {
        _isLoading.value = true
        repository.agregarProductoReutilizado(productoOriginal, reutilizacion, puntos) { success, error ->
            _isLoading.value = false
            onResult(success, error)
        }
    }

    fun logout() {
        repository.logout()
    }
}

class DashboardViewModelFactory(
    private val repository: DashboardRepository = DashboardRepository()
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(DashboardViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return DashboardViewModel(repository) as T
        }
        throw IllegalArgumentException("ViewModel class desconocida")
    }
}
