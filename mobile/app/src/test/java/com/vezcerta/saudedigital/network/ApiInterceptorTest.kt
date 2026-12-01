package com.vezcerta.saudedigital.network

import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.util.network.UnresolvedAddressException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class ApiInterceptorTest {

    @Test
    fun `executar retorna Sucesso quando requisicao conclui sem erro`() = runBlocking {
        val resultado = ApiInterceptor.executar { "ok" }

        assertEquals(ApiResult.Sucesso("ok"), resultado)
    }

    @Test
    fun `executar intercepta IOException sem lancar excecao`() = runBlocking {
        val causa = IOException("falha de rede")
        val resultado = ApiInterceptor.executar<String> { throw causa }

        assertTrue(resultado is ApiResult.Erro)
        val erro = resultado as ApiResult.Erro
        assertEquals("Sem conexão com a internet. Verifique sua rede e tente novamente.", erro.mensagem)
        assertSame(causa, erro.causa)
    }

    @Test
    fun `executar intercepta UnresolvedAddressException sem lancar excecao`() = runBlocking {
        val causa = UnresolvedAddressException()
        val resultado = ApiInterceptor.executar<String> { throw causa }

        assertTrue(resultado is ApiResult.Erro)
        val erro = resultado as ApiResult.Erro
        assertEquals("Sem conexão com a internet. Verifique sua rede e tente novamente.", erro.mensagem)
        assertSame(causa, erro.causa)
    }

    @Test
    fun `executar intercepta HttpRequestTimeoutException sem lancar excecao`() = runBlocking {
        val causa = HttpRequestTimeoutException("https://ubs-backend-90zn.onrender.com/paciente/me", 60_000L)
        val resultado = ApiInterceptor.executar<String> { throw causa }

        assertTrue(resultado is ApiResult.Erro)
        val erro = resultado as ApiResult.Erro
        assertEquals("O servidor demorou para responder. Verifique sua conexão e tente novamente.", erro.mensagem)
        assertSame(causa, erro.causa)
    }

    @Test
    fun `executar intercepta erro inesperado usando mensagem padrao`() = runBlocking {
        val causa = IllegalStateException("falha inesperada")
        val resultado = ApiInterceptor.executar<String>(
            mensagemErroPadrao = "Não foi possível carregar os dados do perfil.",
        ) {
            throw causa
        }

        assertTrue(resultado is ApiResult.Erro)
        val erro = resultado as ApiResult.Erro
        assertEquals("Não foi possível carregar os dados do perfil.", erro.mensagem)
        assertSame(causa, erro.causa)
    }
}
