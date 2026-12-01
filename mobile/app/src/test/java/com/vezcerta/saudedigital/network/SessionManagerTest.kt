package com.vezcerta.saudedigital.network

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class SessionManagerTest {

    @Before
    fun setUp() {
        SessionManager.limparSessao()
    }

    @After
    fun tearDown() {
        SessionManager.limparSessao()
    }

    @Test
    fun `estado inicial nao autenticado possui token e paciente nulos`() {
        assertNull(SessionManager.tokenAtual())
        assertFalse(SessionManager.estaAutenticado())
        assertNull(SessionManager.accessToken.value)
        assertNull(SessionManager.paciente.value)
    }

    @Test
    fun `salvarSessao atualiza token, estado autenticado e paciente`() {
        val paciente = PacienteSessao(
            id = 10,
            nome = "Maria Silva",
            cpf = "12345678901",
            dataNascimento = "01/01/1990",
            email = "maria@exemplo.com",
            telefone = "(88) 99999-0000",
            endereco = "Rua A, 123",
        )

        SessionManager.salvarSessao("token-jwt-123", paciente)

        assertEquals("token-jwt-123", SessionManager.tokenAtual())
        assertTrue(SessionManager.estaAutenticado())
        assertEquals("token-jwt-123", SessionManager.accessToken.value)
        assertEquals(paciente, SessionManager.paciente.value)
    }

    @Test
    fun `estaAutenticado retorna false quando token esta em branco`() {
        val paciente = PacienteSessao(id = 1, nome = "João")

        SessionManager.salvarSessao("   ", paciente)

        assertEquals("   ", SessionManager.tokenAtual())
        assertFalse(SessionManager.estaAutenticado())
        assertEquals("   ", SessionManager.accessToken.value)
        assertEquals(paciente, SessionManager.paciente.value)
    }

    @Test
    fun `limparSessao limpa token, estado autenticado e paciente`() {
        val paciente = PacienteSessao(id = 2, nome = "Ana")
        SessionManager.salvarSessao("token-valido", paciente)

        SessionManager.limparSessao()

        assertNull(SessionManager.tokenAtual())
        assertFalse(SessionManager.estaAutenticado())
        assertNull(SessionManager.accessToken.value)
        assertNull(SessionManager.paciente.value)
    }

    @Test
    fun `sobrescrita de sessao atualiza token e paciente para novos valores`() {
        val primeiroPaciente = PacienteSessao(id = 1, nome = "Primeiro Paciente")
        val segundoPaciente = PacienteSessao(
            id = 2,
            nome = "Segundo Paciente",
            email = "segundo@exemplo.com",
        )

        SessionManager.salvarSessao("token-1", primeiroPaciente)
        SessionManager.salvarSessao("token-2", segundoPaciente)

        assertEquals("token-2", SessionManager.tokenAtual())
        assertTrue(SessionManager.estaAutenticado())
        assertEquals("token-2", SessionManager.accessToken.value)
        assertEquals(segundoPaciente, SessionManager.paciente.value)
    }
}
