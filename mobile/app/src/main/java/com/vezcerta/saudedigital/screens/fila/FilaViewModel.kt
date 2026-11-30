package com.vezcerta.saudedigital.screens.fila

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class FilaViewModel(
    private val repository: FilaRepository = FilaRepository(),
) : ViewModel() {

    private val _abas = MutableStateFlow<Map<String, String>>(emptyMap())
    val abas: StateFlow<Map<String, String>> = _abas.asStateFlow()

    var selectedTabIndex by mutableIntStateOf(0)
        private set

    private val _fila = MutableStateFlow<List<PacienteFila>>(emptyList())
    val fila: StateFlow<List<PacienteFila>> = _fila.asStateFlow()

    init {
        carregarAbas()
    }

    fun carregarAbas() {
        viewModelScope.launch {
            try {
                _abas.value = repository.obterProfissionais()
                if (_abas.value.isNotEmpty()) {
                    mudarFila(0)
                }
            } catch (_: Exception) {
                _abas.value = emptyMap()
            }
        }
    }

    fun mudarFila(index: Int) {
        val keys = _abas.value.keys.toList()
        if (keys.isNotEmpty() && (index !in keys.indices)) return
        selectedTabIndex = index
        val key = keys.getOrNull(index) ?: ""
        viewModelScope.launch {
            try {
                _fila.value = repository.obterFila(key)
            } catch (_: Exception) {
                _fila.value = emptyList()
            }
        }
    }

    companion object {
        fun factory(repository: FilaRepository = FilaRepository()): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return FilaViewModel(repository) as T
                }
            }
    }
}
