package com.vezcerta.saudedigital.screens.changeposition

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class ChangePositionViewModel(
    estadoInicial: ChangePositionUiState = ChangePositionUiState(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(estadoInicial)
    val uiState: StateFlow<ChangePositionUiState> = _uiState.asStateFlow()

    fun atualizarPosicao(
        posicaoAnterior: Int,
        novaPosicao: Int,
        especialidade: String,
        medico: String,
        horarioAtualizacao: String,
    ) {
        _uiState.update {
            it.copy(
                posicaoAnterior = posicaoAnterior,
                novaPosicao = novaPosicao,
                especialidade = especialidade,
                medico = medico,
                horarioAtualizacao = horarioAtualizacao,
            )
        }
    }

    companion object {
        fun factory(
            estadoInicial: ChangePositionUiState = ChangePositionUiState(),
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return ChangePositionViewModel(estadoInicial) as T
            }
        }
    }
}
