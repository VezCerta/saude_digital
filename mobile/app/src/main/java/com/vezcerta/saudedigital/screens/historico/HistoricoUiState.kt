package com.vezcerta.saudedigital.screens.historico

/** Estados da tela de Histórico de Consultas. */
sealed interface HistoricoUiState {
    data object Loading : HistoricoUiState
    data class Success(
        val nomePaciente: String,
        val total: Int,
        val consultas: List<ConsultaHistoricoItem>,
    ) : HistoricoUiState
    data class Error(val mensagem: String) : HistoricoUiState
}
