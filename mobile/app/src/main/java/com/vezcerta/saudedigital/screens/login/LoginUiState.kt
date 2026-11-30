package com.vezcerta.saudedigital.screens.login

data class LoginUiState(
    val identificador: String = "",
    val senha: String = "",
    val senhaVisivel: Boolean = false,
    val erroIdentificador: String? = null,
    val erroSenha: String? = null,
    val erroGeral: String? = null,
    val carregando: Boolean = false,
)

sealed interface LoginEvent {
    data object LoginRealizado : LoginEvent
}
