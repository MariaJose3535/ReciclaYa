package com.example.reciclaya.ui.stats

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.reciclaya.data.model.ProductoEscaneado
import com.example.reciclaya.data.repository.DashboardRepository
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.util.Calendar

data class MaterialStatItem(
    val nombre: String,
    val icono: String,
    val count: Int,
    val kg: Double,
    val porcentaje: Int
)

data class StatsState(
    val periodo: String = "Mes", // "Semana", "Mes", "Año"
    val ecoPuntos: Int = 110,
    val kgReciclados: Double = 1.41,
    val co2Evitado: Double = 1.99,
    val arbolesEquiv: Double = 0.1,
    val aguaAhorrada: Int = 9,
    val energiaRecuperada: Double = 3.0,
    val itemsPorDia: List<Int> = listOf(0, 0, 0, 0, 0, 0, 0), // L, M, M, J, V, S, D
    val materiales: List<MaterialStatItem> = emptyList()
)

class StatsViewModel(
    private val repository: DashboardRepository = DashboardRepository()
) : ViewModel() {

    private val _statsState = MutableLiveData(StatsState())
    val statsState: LiveData<StatsState> get() = _statsState

    private var todosLosProductos: List<ProductoEscaneado> = emptyList()

    init {
        cargarDatos()
    }

    fun cargarDatos() {
        viewModelScope.launch {
            repository.getProductosEscaneados().collectLatest { result ->
                result.onSuccess { productos ->
                    todosLosProductos = productos
                    recalcularEstadisticas(_statsState.value?.periodo ?: "Mes")
                }
            }
        }
    }

    fun setPeriodo(periodo: String) {
        recalcularEstadisticas(periodo)
    }

    private fun recalcularEstadisticas(periodo: String) {
        val calendar = Calendar.getInstance()
        val currentTime = calendar.timeInMillis

        val productosFiltrados = when (periodo) {
            "Semana" -> {
                // Últimos 7 días
                val limit = currentTime - 7L * 24 * 3600 * 1000
                todosLosProductos.filter { it.fechaEscaneo >= limit }
            }
            "Mes" -> {
                // Mes actual (mismo mes y año que hoy)
                val currentMonth = calendar.get(Calendar.MONTH)
                val currentYear = calendar.get(Calendar.YEAR)
                todosLosProductos.filter {
                    val cal = Calendar.getInstance().apply { timeInMillis = it.fechaEscaneo }
                    cal.get(Calendar.MONTH) == currentMonth && cal.get(Calendar.YEAR) == currentYear
                }
            }
            "Año" -> {
                // Año actual
                val currentYear = calendar.get(Calendar.YEAR)
                todosLosProductos.filter {
                    val cal = Calendar.getInstance().apply { timeInMillis = it.fechaEscaneo }
                    cal.get(Calendar.YEAR) == currentYear
                }
            }
            else -> todosLosProductos
        }

        var totalPuntos = 110 // Base inicial
        for (p in productosFiltrados) {
            totalPuntos += p.puntos
        }

        val kgReciclados = String.format(java.util.Locale.US, "%.2f", productosFiltrados.size * 0.141).toDouble()
        val co2Evitado = String.format(java.util.Locale.US, "%.2f", productosFiltrados.size * 0.199).toDouble()
        val arbolesEquiv = String.format(java.util.Locale.US, "%.1f", productosFiltrados.size * 0.05).toDouble()
        val aguaAhorrada = productosFiltrados.size * 6
        val energiaRecuperada = String.format(java.util.Locale.US, "%.1f", productosFiltrados.size * 2.0).toDouble()

        // Ítems por día (L, M, M, J, V, S, D) -> índices 0 a 6
        val diasCounts = MutableList(7) { 0 }
        for (p in productosFiltrados) {
            calendar.timeInMillis = p.fechaEscaneo
            val dayOfWeek = calendar.get(Calendar.DAY_OF_WEEK) // Sunday=1, Monday=2, ..., Saturday=7
            val index = when (dayOfWeek) {
                Calendar.MONDAY -> 0
                Calendar.TUESDAY -> 1
                Calendar.WEDNESDAY -> 2
                Calendar.THURSDAY -> 3
                Calendar.FRIDAY -> 4
                Calendar.SATURDAY -> 5
                Calendar.SUNDAY -> 6
                else -> 0
            }
            diasCounts[index]++
        }

        // Materiales: Plástico, Vidrio, Papel, Metal, Orgánico, Electrónico
        fun String.normalizeStr() = this.lowercase()
            .replace("á", "a").replace("é", "e").replace("í", "i").replace("ó", "o").replace("ú", "u")

        val plasticos = productosFiltrados.filter { it.material.normalizeStr().contains("plast") }
        val vidrios = productosFiltrados.filter { it.material.normalizeStr().contains("vidrio") || it.material.normalizeStr().contains("cristal") }
        val papeles = productosFiltrados.filter { it.material.normalizeStr().contains("papel") }
        val metales = productosFiltrados.filter { it.material.normalizeStr().contains("metal") || it.material.normalizeStr().contains("alumin") }
        val organicos = productosFiltrados.filter { it.material.normalizeStr().contains("organ") || it.material.normalizeStr().contains("compost") }
        val electronicos = productosFiltrados.filter { it.material.normalizeStr().contains("elect") || it.material.normalizeStr().contains("aparato") }

        val maxCount = maxOf(
            plasticos.size, vidrios.size, papeles.size, metales.size, organicos.size, electronicos.size, 1
        ).toFloat()

        val materialesList = listOf(
            MaterialStatItem("Plástico", "🧴", plasticos.size, String.format(java.util.Locale.US, "%.2f", plasticos.size * 0.035).toDouble(), ((plasticos.size / maxCount) * 100).toInt()),
            MaterialStatItem("Vidrio", "🍾", vidrios.size, String.format(java.util.Locale.US, "%.2f", vidrios.size * 0.30).toDouble(), ((vidrios.size / maxCount) * 100).toInt()),
            MaterialStatItem("Papel", "📦", papeles.size, String.format(java.util.Locale.US, "%.2f", papeles.size * 0.20).toDouble(), ((papeles.size / maxCount) * 100).toInt()),
            MaterialStatItem("Metal", "🥫", metales.size, String.format(java.util.Locale.US, "%.2f", metales.size * 0.05).toDouble(), ((metales.size / maxCount) * 100).toInt()),
            MaterialStatItem("Orgánico", "🍌", organicos.size, String.format(java.util.Locale.US, "%.2f", organicos.size * 0.05).toDouble(), ((organicos.size / maxCount) * 100).toInt()),
            MaterialStatItem("Electrónico", "📱", electronicos.size, String.format(java.util.Locale.US, "%.2f", electronicos.size * 0.18).toDouble(), ((electronicos.size / maxCount) * 100).toInt())
        )

        _statsState.value = StatsState(
            periodo = periodo,
            ecoPuntos = totalPuntos,
            kgReciclados = kgReciclados,
            co2Evitado = co2Evitado,
            arbolesEquiv = arbolesEquiv,
            aguaAhorrada = aguaAhorrada,
            energiaRecuperada = energiaRecuperada,
            itemsPorDia = diasCounts,
            materiales = materialesList
        )
    }
}

class StatsViewModelFactory : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(StatsViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return StatsViewModel() as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
