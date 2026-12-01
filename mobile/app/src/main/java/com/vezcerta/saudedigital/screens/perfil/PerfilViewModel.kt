package com.vezcerta.saudedigital.screens.perfil

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.vezcerta.saudedigital.network.ApiResult
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class PerfilViewModel(
    private val repository: PerfilRepository = PerfilRepositoryImpl(),
) : ViewModel() {

    private val _uiState = MutableStateFlow<PerfilUiState>(PerfilUiState.Loading)
    val uiState: StateFlow<PerfilUiState> = _uiState.asStateFlow()

    private var carregamentoJob: Job? = null

    init {
        recarregar()
    }

    fun recarregar() {
        carregamentoJob?.cancel()
        carregamentoJob = viewModelScope.launch {
            _uiState.value = PerfilUiState.Loading
            when (val resultado = repository.obterPerfil()) {
                is ApiResult.Sucesso -> {
                    _uiState.value = PerfilUiState.Success(resultado.dados)
                }
                is ApiResult.Erro -> {
                    _uiState.value = PerfilUiState.Error(
                        errorMessage = resultado.mensagem.takeIf { it.isNotBlank() }
                            ?: "Não foi possível carregar os dados do perfil.",
                    )
                }
            }
        }
    }

    companion object {
        fun factory(
            repository: PerfilRepository = PerfilRepositoryImpl(),
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return PerfilViewModel(repository) as T
            }
        }
    }
}
