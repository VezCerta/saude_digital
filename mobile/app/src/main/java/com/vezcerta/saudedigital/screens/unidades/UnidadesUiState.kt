package com.vezcerta.saudedigital.screens.unidades

data class UnidadeSaude(
    val nome: String,
    val cidade: String,
    val ruaENumero: String,
    val bairro: String,
    val latitude: Double,
    val longitude: Double,
) {
    fun toInfoItems(): List<Pair<String, String>> = listOf(
        "Cidade" to cidade,
        "Rua e Nº" to ruaENumero,
        "Bairro" to bairro,
    )
}

sealed interface UnidadesUiState {
    data object Loading : UnidadesUiState
    data class Success(val unidade: UnidadeSaude) : UnidadesUiState
    data class Error(val mensagem: String) : UnidadesUiState
}
