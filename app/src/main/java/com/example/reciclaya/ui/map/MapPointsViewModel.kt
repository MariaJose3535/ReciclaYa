package com.example.reciclaya.ui.map

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.reciclaya.data.model.CentroReciclaje
import com.example.reciclaya.data.repository.MapPointsRepository
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class MapPointsViewModel(
    private val repository: MapPointsRepository = MapPointsRepository()
) : ViewModel() {

    private val _centrosState = MutableLiveData<List<CentroReciclaje>>()
    val centrosState: LiveData<List<CentroReciclaje>> get() = _centrosState

    private val _filteredCentrosState = MutableLiveData<List<CentroReciclaje>>()
    val filteredCentrosState: LiveData<List<CentroReciclaje>> get() = _filteredCentrosState

    private val _activeFilter = MutableLiveData<String>("Todos")
    val activeFilter: LiveData<String> get() = _activeFilter

    private val _isLoading = MutableLiveData<Boolean>(true)
    val isLoading: LiveData<Boolean> get() = _isLoading

    private val _errorMessage = MutableLiveData<String?>()
    val errorMessage: LiveData<String?> get() = _errorMessage

    init {
        cargarCentros()
    }

    fun cargarCentros() {
        viewModelScope.launch {
            _isLoading.value = true
            repository.getCentrosReciclaje().collectLatest { result ->
                _isLoading.value = false
                result.onSuccess { list ->
                    _centrosState.value = list
                    aplicarFiltro(_activeFilter.value ?: "Todos")
                }.onFailure {
                    _errorMessage.value = it.localizedMessage
                }
            }
        }
    }

    fun aplicarFiltro(material: String) {
        _activeFilter.value = material
        val todos = _centrosState.value ?: emptyList()

        if (material == "Todos" || material.isBlank()) {
            _filteredCentrosState.value = todos
        } else {
            val filtrados = todos.filter { centro ->
                centro.materialesAceptados.any { mat ->
                    mat.contains(material, ignoreCase = true)
                }
            }
            _filteredCentrosState.value = filtrados
        }
    }
}

class MapPointsViewModelFactory(
    private val repository: MapPointsRepository = MapPointsRepository()
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MapPointsViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return MapPointsViewModel(repository) as T
        }
        throw IllegalArgumentException("ViewModel class desconocida")
    }
}
