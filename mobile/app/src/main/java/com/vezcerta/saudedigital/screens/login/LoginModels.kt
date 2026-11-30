package com.vezcerta.saudedigital.screens.login

import com.vezcerta.saudedigital.network.PacienteSessao

data class LoginRequest(
    val login: String,
    val senha: String,
)

data class LoginResponse(
    val accessToken: String,
    val paciente: PacienteSessao,
)

data class ApiErrorResponse(
    val message: Any? = null,
    val error: String? = null,
    val statusCode: Int? = null,
) {
    fun mensagemLegivel(): String? = when (message) {
        is String -> message.takeIf { it.isNotBlank() }
        is List<*> -> message.filterIsInstance<String>()
            .filter { it.isNotBlank() }
            .joinToString("\n")
            .takeIf { it.isNotBlank() }
        else -> null
    }
}

sealed interface LoginResult {
    data class Sucesso(val response: LoginResponse) : LoginResult
    data class Erro(val mensagem: String) : LoginResult
}
