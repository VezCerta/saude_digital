package com.vezcerta.saudedigital.screens.changeposition

data class ChangePositionUiState(
    val posicaoAnterior: Int = 0,
    val novaPosicao: Int = 0,
    val especialidade: String = "",
    val medico: String = "",
    val horarioAtualizacao: String = "",
)
