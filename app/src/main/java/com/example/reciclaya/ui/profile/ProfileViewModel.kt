package com.example.reciclaya.ui.profile

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.reciclaya.data.model.EcoPuntos
import com.example.reciclaya.data.model.User
import com.example.reciclaya.data.repository.ProfileRepository
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

data class LevelProgressState(
    val currentPoints: Int = 110,
    val targetPoints: Int = 150,
    val percentageProgress: Int = 73,
    val currentLevel: String = "Brote 🌿",
    val nextLevelName: String = "Árbol 🌲"
)

class ProfileViewModel(
    private val repository: ProfileRepository = ProfileRepository()
) : ViewModel() {

    private val _userState = MutableLiveData<User>()
    val userState: LiveData<User> get() = _userState

    private val _ecoPuntosState = MutableLiveData<EcoPuntos>()
    val ecoPuntosState: LiveData<EcoPuntos> get() = _ecoPuntosState

    private val _levelProgressState = MutableLiveData<LevelProgressState>()
    val levelProgressState: LiveData<LevelProgressState> get() = _levelProgressState

    private val _isLoading = MutableLiveData<Boolean>(true)
    val isLoading: LiveData<Boolean> get() = _isLoading

    private val _ratingSuccess = MutableLiveData<Boolean>()
    val ratingSuccess: LiveData<Boolean> get() = _ratingSuccess

    private val _errorMessage = MutableLiveData<String?>()
    val errorMessage: LiveData<String?> get() = _errorMessage

    init {
        cargarDatosPerfil()
    }

    fun cargarDatosPerfil() {
        viewModelScope.launch {
            _isLoading.value = true

            launch {
                repository.getUserData().collectLatest { result ->
                    result.onSuccess { _userState.value = it }
                        .onFailure { _errorMessage.value = it.localizedMessage }
                }
            }

            launch {
                repository.getEcoPuntos().collectLatest { result ->
                    _isLoading.value = false
                    result.onSuccess { eco ->
                        _ecoPuntosState.value = eco
                        calcularProgresoNivel(eco.puntosTotales)
                    }.onFailure {
                        _errorMessage.value = it.localizedMessage
                    }
                }
            }
        }
    }

    private fun calcularProgresoNivel(puntos: Int) {
        val (objetivoPuntos, siguienteNivel) = repository.obtenerSiguienteObjetivoNivel(puntos)
        val nivelActual = repository.calcularNivel(puntos)

        val basePuntosMin = when (nivelActual) {
            "Semilla 🌱" -> 0
            "Brote 🌿" -> 50
            "Árbol 🌲" -> 150
            "Bosque 🌳" -> 400
            "Planeta Verde 🌍" -> 800
            else -> 0
        }

        val rango = (objetivoPuntos - basePuntosMin).coerceAtLeast(1)
        val avanceEnRango = (puntos - basePuntosMin).coerceAtLeast(0)
        val porcentaje = ((avanceEnRango.toDouble() / rango.toDouble()) * 100).toInt().coerceIn(0, 100)

        _levelProgressState.value = LevelProgressState(
            currentPoints = puntos,
            targetPoints = objetivoPuntos,
            percentageProgress = porcentaje,
            currentLevel = nivelActual,
            nextLevelName = siguienteNivel
        )
    }

    fun enviarValoracion(estrellas: Int, comentario: String) {
        // Guardar sin activar el indicador de carga global de la pantalla
        repository.guardarValoracion(estrellas, comentario) { success, error ->
            if (success) {
                _ratingSuccess.value = true
            } else {
                _errorMessage.value = error ?: "Error al guardar valoración"
            }
        }
    }

    fun logout() {
        repository.logout()
    }
}

class ProfileViewModelFactory(
    private val repository: ProfileRepository = ProfileRepository()
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ProfileViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return ProfileViewModel(repository) as T
        }
        throw IllegalArgumentException("ViewModel class desconocida")
    }
}
