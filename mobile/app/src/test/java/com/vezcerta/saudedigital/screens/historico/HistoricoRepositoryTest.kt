package com.vezcerta.saudedigital.screens.historico

import com.vezcerta.saudedigital.network.ApiResult
import com.vezcerta.saudedigital.testutil.FakeSessionStore
import com.vezcerta.saudedigital.testutil.criarMockHttpClient
import com.vezcerta.saudedigital.testutil.jsonHeaders
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class HistoricoRepositoryTest {

    @Test
    fun `obterHistorico retorna 200 OK e mapeia lista de ConsultaHistoricoItem`() = runTest {
        var metodoCapturado: HttpMethod? = null
        var caminhoCapturado: String? = null
        val client = criarMockHttpClient { request ->
            metodoCapturado = request.method
            caminhoCapturado = request.url.encodedPath
            respond(
                content = """
                    {
                      "total": 2,
                      "consultas": [
                        {
                          "id": 15,
                          "profissional": {
                            "id": 3,
                            "nome": "Dra. Cristiane Cardoso",
                            "cargo": "Médica"
                          },
                          "data": "2026-09-24T13:00:00.000Z",
                          "situacao": "Atendido"
                        },
                        {
                          "id": 16,
                          "profissional": null,
                          "data": null,
                          "situacao": "   "
                        }
                      ]
                    }
                """.trimIndent(),
                status = HttpStatusCode.OK,
                headers = jsonHeaders(),
            )
        }
        val sessionStore = FakeSessionStore(tokenInicial = "token-valido")
        val repository = HistoricoRepositoryImpl(
            client = client,
            sessionStore = sessionStore,
            ioDispatcher = StandardTestDispatcher(testScheduler),
        )

        val resultado = repository.obterHistorico()

        assertEquals(HttpMethod.Get, metodoCapturado)
        assertEquals("/paciente/consultas", caminhoCapturado)
        assertEquals(0, sessionStore.limparSessaoCount)
        assertEquals(
            ApiResult.Sucesso(
                listOf(
                    ConsultaHistoricoItem(
                        id = 15,
                        profissionalNome = "Dra. Cristiane Cardoso",
                        dataFormatada = "24/09/2026",
                        situacao = "Atendido",
                    ),
                    ConsultaHistoricoItem(
                        id = 16,
                        profissionalNome = "Profissional não informado",
                        dataFormatada = "Data não informada",
                        situacao = "Não informada",
                    ),
                ),
            ),
            resultado,
        )
    }

    @Test
    fun `obterHistorico com HTTP 401 limpa sessao e retorna ApiResult Erro com statusCode 401`() =
        runTest {
            val client = criarMockHttpClient {
                respond(
                    content = """{"message":"Unauthorized"}""",
                    status = HttpStatusCode.Unauthorized,
                    headers = jsonHeaders(),
                )
            }
            val sessionStore = FakeSessionStore(tokenInicial = "token-expirado")
            val repository = HistoricoRepositoryImpl(
                client = client,
                sessionStore = sessionStore,
                ioDispatcher = StandardTestDispatcher(testScheduler),
            )

            val resultado = repository.obterHistorico()

            assertTrue(resultado is ApiResult.Erro)
            val erro = resultado as ApiResult.Erro
            assertEquals(401, erro.statusCode)
            assertEquals("Sessão expirada. Faça login novamente.", erro.mensagem)
            assertEquals(1, sessionStore.limparSessaoCount)
            assertNull(sessionStore.tokenAtual())
        }

    @Test
    fun `obterHistorico com HTTP 500 retorna ApiResult Erro sem limpar sessao`() = runTest {
        val client = criarMockHttpClient {
            respond(
                content = """{"message":"Internal Server Error"}""",
                status = HttpStatusCode.InternalServerError,
                headers = jsonHeaders(),
            )
        }
        val sessionStore = FakeSessionStore(tokenInicial = "token-valido")
        val repository = HistoricoRepositoryImpl(
            client = client,
            sessionStore = sessionStore,
            ioDispatcher = StandardTestDispatcher(testScheduler),
        )

        val resultado = repository.obterHistorico()

        assertTrue(resultado is ApiResult.Erro)
        val erro = resultado as ApiResult.Erro
        assertEquals(500, erro.statusCode)
        assertEquals(0, sessionStore.limparSessaoCount)
        assertEquals("token-valido", sessionStore.tokenAtual())
    }

    @Test
    fun `obterHistorico com IOException retorna ApiResult Erro sem limpar sessao`() = runTest {
        val client = criarMockHttpClient {
            throw IOException("falha de rede")
        }
        val sessionStore = FakeSessionStore(tokenInicial = "token-valido")
        val repository = HistoricoRepositoryImpl(
            client = client,
            sessionStore = sessionStore,
            ioDispatcher = StandardTestDispatcher(testScheduler),
        )

        val resultado = repository.obterHistorico()

        assertTrue(resultado is ApiResult.Erro)
        val erro = resultado as ApiResult.Erro
        assertNull(erro.statusCode)
        assertTrue(erro.causa is IOException)
        assertEquals(0, sessionStore.limparSessaoCount)
        assertEquals("token-valido", sessionStore.tokenAtual())
    }
}
