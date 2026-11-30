package com.vezcerta.saudedigital.screens.login

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class LoginViewModelTest {

    @Test
    fun `rejeita identificador vazio ou invalido`() {
        assertNotNull(LoginViewModel.validarIdentificador(""))
        assertNotNull(LoginViewModel.validarIdentificador("   "))
        assertNotNull(LoginViewModel.validarIdentificador("email-invalido"))
        assertNotNull(LoginViewModel.validarIdentificador("abc@"))
        assertNotNull(LoginViewModel.validarIdentificador("1234567890"))
    }

    @Test
    fun `aceita email valido e cpf com ou sem pontuacao`() {
        assertNull(LoginViewModel.validarIdentificador("paciente@exemplo.com"))
        assertNull(LoginViewModel.validarIdentificador("12345678901"))
        assertNull(LoginViewModel.validarIdentificador("123.456.789-01"))
    }

    @Test
    fun `valida senha vazia e nao vazia`() {
        assertNotNull(LoginViewModel.validarSenha(""))
        assertNull(LoginViewModel.validarSenha("123456"))
    }

    @Test
    fun `extrai mensagem de erro de string ou lista do NestJS`() {
        assertEquals(
            "CPF/e-mail ou senha inválidos",
            ApiErrorResponse(message = "CPF/e-mail ou senha inválidos").mensagemLegivel(),
        )
        assertEquals(
            "Erro 1\nErro 2",
            ApiErrorResponse(message = listOf("Erro 1", "Erro 2")).mensagemLegivel(),
        )
        assertNull(ApiErrorResponse(message = "   ").mensagemLegivel())
        assertNull(ApiErrorResponse(message = null).mensagemLegivel())
    }
}
