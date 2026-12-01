package com.vezcerta.saudedigital.screens.fila

import com.vezcerta.saudedigital.network.ApiResult
import com.vezcerta.saudedigital.testutil.FakeSessionStore
import com.vezcerta.saudedigital.testutil.criarMockHttpClient
import com.vezcerta.saudedigital.testutil.jsonHeaders
import com.vezcerta.saudedigital.testutil.lerCorpoTexto
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.plugins.ServerResponseException
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.util.network.UnresolvedAddressException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException

@OptIn(ExperimentalCoroutinesApi::class)
class FilaRepositoryTest {

    @Test
    fun `obterProfissionais faz GET paciente profissionais e retorna lista`() = runTest {
        var capturedRequest: HttpRequestData? = null
        val client = criarMockHttpClient { request ->
            capturedRequest = request
            respond(
                content = """
                    [
                      {"id": 1, "nome": "Dr. João Silva", "cargo": "Clínico Geral"},
                      {"id": 2, "nome": "Dra. Maria Souza", "cargo": null}
                    ]
                """.trimIndent(),
                status = HttpStatusCode.OK,
                headers = jsonHeaders(),
            )
        }
        val sessionStore = FakeSessionStore(tokenInicial = "token-valido")
        val repository = FilaRepositoryImpl(
            client = client,
            sessionStore = sessionStore,
            ioDispatcher = StandardTestDispatcher(testScheduler),
        )

        val result = repository.obterProfissionais()

        assertEquals(HttpMethod.Get, capturedRequest?.method)
        assertEquals("/paciente/profissionais", capturedRequest?.url?.encodedPath)
        assertEquals(
            ApiResult.Sucesso(
                listOf(
                    ProfissionalFilaDto(id = 1, nome = "Dr. João Silva", cargo = "Clínico Geral"),
                    ProfissionalFilaDto(id = 2, nome = "Dra. Maria Souza", cargo = null),
                )
            ),
            result,
        )
    }

    @Test
    fun `obterFila com profissionalId envia query param e mapeia resposta`() = runTest {
        var capturedRequest: HttpRequestData? = null
        val client = criarMockHttpClient { request ->
            capturedRequest = request
            respond(
                content = """
                    {
                      "profissional": {"id": 7, "nome": "Dr. Carlos Mendes", "cargo": "Cardiologia"},
                      "minhaPosicao": 2,
                      "fila": [
                        {"posicao": 1, "nome": "Ana", "voce": false},
                        {"posicao": 2, "nome": "Você", "voce": true}
                      ]
                    }
                """.trimIndent(),
                status = HttpStatusCode.OK,
                headers = jsonHeaders(),
            )
        }
        val repository = FilaRepositoryImpl(
            client = client,
            sessionStore = FakeSessionStore("token"),
            ioDispatcher = StandardTestDispatcher(testScheduler),
        )

        val result = repository.obterFila(7)

        assertEquals(HttpMethod.Get, capturedRequest?.method)
        assertEquals("/paciente/fila", capturedRequest?.url?.encodedPath)
        assertEquals("7", capturedRequest?.url?.parameters?.get("profissionalId"))
        assertEquals(
            ApiResult.Sucesso(
                FilaResponseDto(
                    profissional = ProfissionalFilaDto(id = 7, nome = "Dr. Carlos Mendes", cargo = "Cardiologia"),
                    minhaPosicao = 2,
                    fila = listOf(
                        PacienteFila(posicao = 1, nome = "Ana", voce = false),
                        PacienteFila(posicao = 2, nome = "Você", voce = true),
                    ),
                )
            ),
            result,
        )
    }

    @Test
    fun `obterFila com null nao envia query param profissionalId`() = runTest {
        var capturedRequest: HttpRequestData? = null
        val client = criarMockHttpClient { request ->
            capturedRequest = request
            respond(
                content = """{"minhaPosicao": 1, "fila": []}""",
                status = HttpStatusCode.OK,
                headers = jsonHeaders(),
            )
        }
        val repository = FilaRepositoryImpl(
            client = client,
            sessionStore = FakeSessionStore("token"),
            ioDispatcher = StandardTestDispatcher(testScheduler),
        )

        val result = repository.obterFila(null)

        assertEquals(HttpMethod.Get, capturedRequest?.method)
        assertEquals("/paciente/fila", capturedRequest?.url?.encodedPath)
        assertFalse(capturedRequest?.url?.parameters?.contains("profissionalId") ?: true)
        assertEquals(ApiResult.Sucesso(FilaResponseDto(minhaPosicao = 1, fila = emptyList())), result)
    }

    @Test
    fun `obterEstimativa com profissionalId envia query param e mapeia resposta`() = runTest {
        var capturedRequest: HttpRequestData? = null
        val client = criarMockHttpClient { request ->
            capturedRequest = request
            respond(
                content = """
                    {
                      "profissional": {"id": 7, "nome": "Dr. Carlos Mendes", "cargo": "Cardiologia"},
                      "minhaPosicao": 3,
                      "aFrente": 2,
                      "estimativaMinutos": 25
                    }
                """.trimIndent(),
                status = HttpStatusCode.OK,
                headers = jsonHeaders(),
            )
        }
        val repository = FilaRepositoryImpl(
            client = client,
            sessionStore = FakeSessionStore("token"),
            ioDispatcher = StandardTestDispatcher(testScheduler),
        )

        val result = repository.obterEstimativa(7)

        assertEquals(HttpMethod.Get, capturedRequest?.method)
        assertEquals("/paciente/estimativa", capturedRequest?.url?.encodedPath)
        assertEquals("7", capturedRequest?.url?.parameters?.get("profissionalId"))
        assertEquals(
            ApiResult.Sucesso(
                EstimativaResponseDto(
                    profissional = ProfissionalFilaDto(id = 7, nome = "Dr. Carlos Mendes", cargo = "Cardiologia"),
                    minhaPosicao = 3,
                    aFrente = 2,
                    estimativaMinutos = 25,
                )
            ),
            result,
        )
    }

    @Test
    fun `obterEstimativa com null nao envia query param profissionalId`() = runTest {
        var capturedRequest: HttpRequestData? = null
        val client = criarMockHttpClient { request ->
            capturedRequest = request
            respond(
                content = """{"minhaPosicao": 2, "aFrente": 1, "estimativaMinutos": 10}""",
                status = HttpStatusCode.OK,
                headers = jsonHeaders(),
            )
        }
        val repository = FilaRepositoryImpl(
            client = client,
            sessionStore = FakeSessionStore("token"),
            ioDispatcher = StandardTestDispatcher(testScheduler),
        )

        val result = repository.obterEstimativa(null)

        assertEquals(HttpMethod.Get, capturedRequest?.method)
        assertEquals("/paciente/estimativa", capturedRequest?.url?.encodedPath)
        assertFalse(capturedRequest?.url?.parameters?.contains("profissionalId") ?: true)
        assertEquals(
            ApiResult.Sucesso(EstimativaResponseDto(minhaPosicao = 2, aFrente = 1, estimativaMinutos = 10)),
            result,
        )
    }

    @Test
    fun `solicitarCancelamento envia POST com corpo JSON profissionalId 7`() = runTest {
        var capturedRequest: HttpRequestData? = null
        var bodyCapturado: String? = null
        val client = criarMockHttpClient { request ->
            capturedRequest = request
            bodyCapturado = request.lerCorpoTexto()
            respond(
                content = """{"id": 42, "status": "PENDENTE", "dataHoraSolicitacao": "2026-12-01T10:00:00Z"}""",
                status = HttpStatusCode.OK,
                headers = jsonHeaders(),
            )
        }
        val repository = FilaRepositoryImpl(
            client = client,
            sessionStore = FakeSessionStore("token"),
            ioDispatcher = StandardTestDispatcher(testScheduler),
        )

        val result = repository.solicitarCancelamento(7)

        assertEquals(HttpMethod.Post, capturedRequest?.method)
        assertEquals("/paciente/cancelamento", capturedRequest?.url?.encodedPath)
        assertEquals("""{"profissionalId":7}""", bodyCapturado)
        assertEquals(
            ApiResult.Sucesso(
                CancelamentoResponseDto(
                    id = 42,
                    status = "PENDENTE",
                    dataHoraSolicitacao = "2026-12-01T10:00:00Z",
                )
            ),
            result,
        )
    }

    @Test
    fun `erro 401 limpa sessao uma vez e retorna ApiResult Erro com statusCode 401`() = runTest {
        val client = criarMockHttpClient {
            respond(
                content = """{}""",
                status = HttpStatusCode.Unauthorized,
                headers = jsonHeaders(),
            )
        }
        val sessionStore = FakeSessionStore(tokenInicial = "token-expirado")
        val repository = FilaRepositoryImpl(
            client = client,
            sessionStore = sessionStore,
            ioDispatcher = StandardTestDispatcher(testScheduler),
        )

        val result = repository.obterProfissionais()

        assertEquals(1, sessionStore.limparSessaoCount)
        assertNull(sessionStore.tokenAtual())
        assertTrue(result is ApiResult.Erro)
        val erro = result as ApiResult.Erro
        assertEquals(401, erro.statusCode)
        assertEquals("Sessão expirada. Faça login novamente.", erro.mensagem)
        assertTrue(erro.causa is ClientRequestException)
    }

    @Test
    fun `erro 404 com ApiErrorResponse NestJS retorna mensagem legivel sem limpar sessao`() = runTest {
        val client = criarMockHttpClient {
            respond(
                content = """{"message":"Você não está em nenhuma fila","error":"Not Found","statusCode":404}""",
                status = HttpStatusCode.NotFound,
                headers = jsonHeaders(),
            )
        }
        val sessionStore = FakeSessionStore(tokenInicial = "token-valido")
        val repository = FilaRepositoryImpl(
            client = client,
            sessionStore = sessionStore,
            ioDispatcher = StandardTestDispatcher(testScheduler),
        )

        val result = repository.obterFila(7)

        assertEquals(0, sessionStore.limparSessaoCount)
        assertTrue(result is ApiResult.Erro)
        val erro = result as ApiResult.Erro
        assertEquals(404, erro.statusCode)
        assertEquals("Você não está em nenhuma fila", erro.mensagem)
    }

    @Test
    fun `erro 404 com lista de mensagens NestJS concatena mensagens sem limpar sessao`() = runTest {
        val client = criarMockHttpClient {
            respond(
                content = """{"message":["Fila não encontrada","Profissional inválido"],"statusCode":404}""",
                status = HttpStatusCode.NotFound,
                headers = jsonHeaders(),
            )
        }
        val sessionStore = FakeSessionStore(tokenInicial = "token-valido")
        val repository = FilaRepositoryImpl(
            client = client,
            sessionStore = sessionStore,
            ioDispatcher = StandardTestDispatcher(testScheduler),
        )

        val result = repository.obterEstimativa(99)

        assertEquals(0, sessionStore.limparSessaoCount)
        assertTrue(result is ApiResult.Erro)
        val erro = result as ApiResult.Erro
        assertEquals(404, erro.statusCode)
        assertEquals("Fila não encontrada\nProfissional inválido", erro.mensagem)
    }

    @Test
    fun `erro 500 retorna mensagem de servidor indisponivel sem limpar sessao`() = runTest {
        val client = criarMockHttpClient {
            respond(
                content = """{"message":"Internal error"}""",
                status = HttpStatusCode.InternalServerError,
                headers = jsonHeaders(),
            )
        }
        val sessionStore = FakeSessionStore(tokenInicial = "token-valido")
        val repository = FilaRepositoryImpl(
            client = client,
            sessionStore = sessionStore,
            ioDispatcher = StandardTestDispatcher(testScheduler),
        )

        val result = repository.obterProfissionais()

        assertEquals(0, sessionStore.limparSessaoCount)
        assertTrue(result is ApiResult.Erro)
        val erro = result as ApiResult.Erro
        assertEquals(500, erro.statusCode)
        assertEquals("Servidor indisponível no momento. Tente novamente em instantes.", erro.mensagem)
        assertTrue(erro.causa is ServerResponseException)
    }

    @Test
    fun `HttpRequestTimeoutException retorna mensagem de timeout`() = runTest {
        val causa = HttpRequestTimeoutException("https://ubs-backend-90zn.onrender.com/paciente/fila", 60_000L)
        val client = criarMockHttpClient {
            throw causa
        }
        val repository = FilaRepositoryImpl(
            client = client,
            sessionStore = FakeSessionStore("token"),
            ioDispatcher = StandardTestDispatcher(testScheduler),
        )

        val result = repository.obterFila(1)

        assertTrue(result is ApiResult.Erro)
        val erro = result as ApiResult.Erro
        assertEquals("O servidor demorou para responder. Verifique sua conexão e tente novamente.", erro.mensagem)
        assertNull(erro.statusCode)
        assertTrue(erro.causa is HttpRequestTimeoutException)
        assertEquals(causa.message, erro.causa?.message)
    }

    @Test
    fun `UnresolvedAddressException retorna mensagem de sem conexao`() = runTest {
        val causa = UnresolvedAddressException()
        val client = criarMockHttpClient {
            throw causa
        }
        val repository = FilaRepositoryImpl(
            client = client,
            sessionStore = FakeSessionStore("token"),
            ioDispatcher = StandardTestDispatcher(testScheduler),
        )

        val result = repository.obterEstimativa(1)

        assertTrue(result is ApiResult.Erro)
        val erro = result as ApiResult.Erro
        assertEquals("Sem conexão com a internet. Verifique sua rede e tente novamente.", erro.mensagem)
        assertNull(erro.statusCode)
        assertTrue(erro.causa is UnresolvedAddressException)
    }

    @Test
    fun `IOException retorna mensagem de sem conexao`() = runTest {
        val causa = IOException("falha de rede")
        val client = criarMockHttpClient {
            throw causa
        }
        val repository = FilaRepositoryImpl(
            client = client,
            sessionStore = FakeSessionStore("token"),
            ioDispatcher = StandardTestDispatcher(testScheduler),
        )

        val result = repository.solicitarCancelamento(1)

        assertTrue(result is ApiResult.Erro)
        val erro = result as ApiResult.Erro
        assertEquals("Sem conexão com a internet. Verifique sua rede e tente novamente.", erro.mensagem)
        assertNull(erro.statusCode)
        assertTrue(erro.causa is IOException)
        assertEquals(causa.message, erro.causa?.message)
    }

    @Test
    fun `Exception generica retorna mensagem padrao da operacao`() = runTest {
        val causa = IllegalStateException("falha inesperada")
        val client = criarMockHttpClient {
            throw causa
        }
        val repository = FilaRepositoryImpl(
            client = client,
            sessionStore = FakeSessionStore("token"),
            ioDispatcher = StandardTestDispatcher(testScheduler),
        )

        val result = repository.obterProfissionais()

        assertTrue(result is ApiResult.Erro)
        val erro = result as ApiResult.Erro
        assertEquals("Não foi possível carregar as filas. Tente novamente.", erro.mensagem)
        assertNull(erro.statusCode)
        assertTrue(erro.causa is IllegalStateException)
        assertEquals(causa.message, erro.causa?.message)
    }

    @Test
    fun `CancellationException e relancada sem ser convertida em ApiResult Erro`() = runTest {
        val client = criarMockHttpClient {
            throw CancellationException("requisicao cancelada")
        }
        val repository = FilaRepositoryImpl(
            client = client,
            sessionStore = FakeSessionStore("token"),
            ioDispatcher = StandardTestDispatcher(testScheduler),
        )

        try {
            repository.obterProfissionais()
            fail("Esperava que CancellationException fosse relançada")
        } catch (e: CancellationException) {
            assertEquals("requisicao cancelada", e.message)
        }
    }
}
