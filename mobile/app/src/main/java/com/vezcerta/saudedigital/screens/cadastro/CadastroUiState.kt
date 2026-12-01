package com.vezcerta.saudedigital.screens.cadastro

data class CadastroDados(
    val nome: String,
    val cpf: String,
    val cartaoSus: String,
    val email: String,
    val senha: String,
)

data class CadastroRequest(
    val nome: String,
    val identificador: String,
    val cartaoSus: String,
    val email: String,
    val senha: String,
)

internal fun CadastroDados.toRequest(): CadastroRequest = CadastroRequest(
    nome = nome,
    identificador = cpf,
    cartaoSus = cartaoSus,
    email = email,
    senha = senha,
)

sealed interface CadastroResult {
    data object Sucesso : CadastroResult
    data class Erro(val mensagem: String) : CadastroResult
}

data class CadastroUiState(
    val nome: String = "",
    val cpf: String = "",
    val cartaoSus: String = "",
    val email: String = "",
    val senha: String = "",
    val senhaVisivel: Boolean = false,
    val erroNome: String? = null,
    val erroCpf: String? = null,
    val erroSus: String? = null,
    val erroEmail: String? = null,
    val erroSenha: String? = null,
    val erroGeral: String? = null,
    val carregando: Boolean = false,
)

sealed interface CadastroEvent {
    data object CadastroRealizado : CadastroEvent
}
