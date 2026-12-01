package com.vezcerta.saudedigital.network

import com.vezcerta.saudedigital.testutil.criarMockHttpClient
import com.vezcerta.saudedigital.testutil.jsonHeaders
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.plugins.ServerResponseException
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.util.network.UnresolvedAddressException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException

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

    @Test
    fun `executar intercepta ClientRequestException 401 com mensagem de sessao expirada`() = runBlocking {
        val resultado = executarComStatusHttp(status = HttpStatusCode.Unauthorized)

        assertTrue(resultado is ApiResult.Erro)
        val erro = resultado as ApiResult.Erro
        assertEquals("Sessão expirada. Faça login novamente.", erro.mensagem)
        assertEquals(401, erro.statusCode)
        assertTrue(erro.causa is ClientRequestException)
    }

    @Test
    fun `executar intercepta ClientRequestException 400 usando mensagem padrao e statusCode`() = runBlocking {
        val resultado = executarComStatusHttp(
            status = HttpStatusCode.BadRequest,
            mensagemErroPadrao = "Dados inválidos na requisição.",
        )

        assertTrue(resultado is ApiResult.Erro)
        val erro = resultado as ApiResult.Erro
        assertEquals("Dados inválidos na requisição.", erro.mensagem)
        assertEquals(400, erro.statusCode)
        assertTrue(erro.causa is ClientRequestException)
    }

    @Test
    fun `executar intercepta ClientRequestException 404 usando mensagem padrao e statusCode`() = runBlocking {
        val resultado = executarComStatusHttp(
            status = HttpStatusCode.NotFound,
            mensagemErroPadrao = "Recurso não encontrado.",
        )

        assertTrue(resultado is ApiResult.Erro)
        val erro = resultado as ApiResult.Erro
        assertEquals("Recurso não encontrado.", erro.mensagem)
        assertEquals(404, erro.statusCode)
        assertTrue(erro.causa is ClientRequestException)
    }

    @Test
    fun `executar usa callback customizado mensagemErroCliente para status especifico`() = runBlocking {
        val resultado = executarComStatusHttp(
            status = HttpStatusCode.Conflict,
            mensagemErroPadrao = "Erro padrão.",
            mensagemErroCliente = { status ->
                if (status == HttpStatusCode.Conflict) {
                    "Registro já existente."
                } else {
                    "Erro genérico de cliente."
                }
            },
        )

        assertTrue(resultado is ApiResult.Erro)
        val erro = resultado as ApiResult.Erro
        assertEquals("Registro já existente.", erro.mensagem)
        assertEquals(409, erro.statusCode)
        assertTrue(erro.causa is ClientRequestException)
    }

    @Test
    fun `executar intercepta ServerResponseException 500 com mensagem de servidor indisponivel`() = runBlocking {
        val resultado = executarComStatusHttp(status = HttpStatusCode.InternalServerError)

        assertTrue(resultado is ApiResult.Erro)
        val erro = resultado as ApiResult.Erro
        assertEquals("Servidor indisponível no momento. Tente novamente em instantes.", erro.mensagem)
        assertEquals(500, erro.statusCode)
        assertTrue(erro.causa is ServerResponseException)
    }

    @Test
    fun `executar intercepta ServerResponseException 503 com mensagem de servidor indisponivel`() = runBlocking {
        val resultado = executarComStatusHttp(status = HttpStatusCode.ServiceUnavailable)

        assertTrue(resultado is ApiResult.Erro)
        val erro = resultado as ApiResult.Erro
        assertEquals("Servidor indisponível no momento. Tente novamente em instantes.", erro.mensagem)
        assertEquals(503, erro.statusCode)
        assertTrue(erro.causa is ServerResponseException)
    }

    @Test
    fun `executar relanca CancellationException sem encapsular em Erro`() = runBlocking {
        val causa = CancellationException("operacao cancelada")

        val capturada = try {
            ApiInterceptor.executar<String> {
                throw causa
            }
            null
        } catch (e: CancellationException) {
            e
        }

        assertSame(causa, capturada)
    }

    private suspend fun executarComStatusHttp(
        status: HttpStatusCode,
        mensagemErroPadrao: String = "Não foi possível concluir a solicitação. Tente novamente.",
        mensagemErroCliente: ((HttpStatusCode) -> String)? = null,
    ): ApiResult<String> {
        val client = criarMockHttpClient {
            respond(
                content = "",
                status = status,
                headers = jsonHeaders(),
            )
        }
        return try {
            if (mensagemErroCliente != null) {
                ApiInterceptor.executar(
                    mensagemErroPadrao = mensagemErroPadrao,
                    mensagemErroCliente = mensagemErroCliente,
                ) {
                    client.get("teste").bodyAsText()
                }
            } else {
                ApiInterceptor.executar(
                    mensagemErroPadrao = mensagemErroPadrao,
                ) {
                    client.get("teste").bodyAsText()
                }
            }
        } finally {
            client.close()
        }
    }
}
