package com.vezcerta.saudedigital.screens.unidades

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

class UnidadesViewModel(
    private val repository: UnidadesRepository = UnidadesRepositoryImpl(),
) : ViewModel() {

    private val _uiState = MutableStateFlow<UnidadesUiState>(UnidadesUiState.Loading)
    val uiState: StateFlow<UnidadesUiState> = _uiState.asStateFlow()

    init {
        recarregar()
    }

    fun recarregar() {
        viewModelScope.launch {
            _uiState.value = UnidadesUiState.Loading
            try {
                val unidade = repository.obterUnidade()
                _uiState.value = UnidadesUiState.Success(unidade)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.value = UnidadesUiState.Error(
                    e.message?.takeIf { it.isNotBlank() }
                        ?: "Não foi possível carregar os dados da unidade."
                )
            }
        }
    }

    companion object {
        fun factory(
            repository: UnidadesRepository = UnidadesRepositoryImpl(),
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return UnidadesViewModel(repository) as T
            }
        }
    }
}
