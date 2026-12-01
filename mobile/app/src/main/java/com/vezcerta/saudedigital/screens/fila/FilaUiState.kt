package com.vezcerta.saudedigital.screens.fila

sealed interface CancelamentoDialogState {
    data object Oculto : CancelamentoDialogState
    data object Confirmacao : CancelamentoDialogState
    data object Processando : CancelamentoDialogState
    data object Confirmado : CancelamentoDialogState
    data class Erro(val mensagem: String) : CancelamentoDialogState
}

sealed interface FilaEvent {
    data class PosicaoAlterada(
        val posicaoAnterior: Int,
        val novaPosicao: Int,
        val especialidade: String,
        val medico: String,
        val horarioAtualizacao: String,
    ) : FilaEvent
}

data class FilaUiState(
    val profissionais: List<ProfissionalFilaDto> = emptyList(),
    val selectedTabIndex: Int = 0,
    val fila: List<PacienteFila> = emptyList(),
    val minhaPosicao: Int? = null,
    val aFrente: Int? = null,
    val estimativaMinutos: Int? = null,
    val carregando: Boolean = false,
    val erro: String? = null,
    val cancelamentoDialog: CancelamentoDialogState = CancelamentoDialogState.Oculto,
) {
    val nomesAbas: List<String>
        get() = profissionais.map { it.nome }

    val profissionalSelecionado: ProfissionalFilaDto?
        get() = profissionais.getOrNull(selectedTabIndex)

    val profissionalAtual: String
        get() = profissionalSelecionado?.nome.orEmpty()
}
