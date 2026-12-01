package com.vezcerta.saudedigital.screens.historico

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.vezcerta.saudedigital.network.ApiResult
import com.vezcerta.saudedigital.network.SessionManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class HistoricoViewModel(
    private val repository: HistoricoRepository = HistoricoRepositoryImpl(),
) : ViewModel() {

    private val _uiState = MutableStateFlow<HistoricoUiState>(HistoricoUiState.Loading)
    val uiState: StateFlow<HistoricoUiState> = _uiState.asStateFlow()

    private var carregamentoJob: Job? = null

    init {
        recarregar()
    }

    fun recarregar() {
        carregamentoJob?.cancel()
        carregamentoJob = viewModelScope.launch {
            _uiState.value = HistoricoUiState.Loading
            val nomePaciente = SessionManager.paciente.value?.nome
                ?.trim()
                ?.takeIf { it.isNotBlank() }
                ?: "Paciente"

            when (val resultado = repository.obterHistorico()) {
                is ApiResult.Sucesso -> {
                    _uiState.value = HistoricoUiState.Success(
                        nomePaciente = nomePaciente,
                        total = resultado.dados.size,
                        consultas = resultado.dados,
                    )
                }
                is ApiResult.Erro -> {
                    _uiState.value = HistoricoUiState.Error(
                        mensagem = resultado.mensagem.takeIf { it.isNotBlank() }
                            ?: "Não foi possível carregar o histórico de consultas.",
                    )
                }
            }
        }
    }

    companion object {
        fun factory(
            repository: HistoricoRepository = HistoricoRepositoryImpl(),
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return HistoricoViewModel(repository) as T
            }
        }
    }
}
