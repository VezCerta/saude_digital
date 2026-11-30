package com.vezcerta.saudedigital.screens.fila

data class FilaUiState(
    val abas: Map<String, String> = emptyMap(),
    val selectedTabIndex: Int = 0,
    val fila: List<PacienteFila> = emptyList(),
    val carregando: Boolean = false,
    val erro: String? = null,
) {
    val nomesAbas: List<String>
        get() = abas.values.toList()

    val profissionalAtual: String
        get() = nomesAbas.getOrElse(selectedTabIndex) { "" }
}
