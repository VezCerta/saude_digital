package com.vezcerta.saudedigital.screens.fila

data class ProfissionalFilaDto(
    val id: Int = 0,
    val nome: String = "",
    val cargo: String? = null,
)

data class PacienteFila(
    val posicao: Int = 0,
    val nome: String = "",
    val voce: Boolean = false,
) {
    val isUsuario: Boolean
        get() = voce
}

data class FilaResponseDto(
    val profissional: ProfissionalFilaDto? = null,
    val minhaPosicao: Int? = null,
    val fila: List<PacienteFila> = emptyList(),
)

data class EstimativaResponseDto(
    val profissional: ProfissionalFilaDto? = null,
    val minhaPosicao: Int? = null,
    val aFrente: Int? = null,
    val estimativaMinutos: Int? = null,
)

data class CancelamentoRequest(
    val profissionalId: Int? = null,
)

data class CancelamentoResponseDto(
    val id: Int = 0,
    val status: String = "",
    val dataHoraSolicitacao: String? = null,
)
