package com.vezcerta.saudedigital.screens.perfil

import com.vezcerta.saudedigital.network.ApiResult
import com.vezcerta.saudedigital.network.PacienteSessao
import com.vezcerta.saudedigital.network.SessionManager
import com.vezcerta.saudedigital.testutil.FakeSessionStore
import com.vezcerta.saudedigital.testutil.criarMockHttpClient
import com.vezcerta.saudedigital.testutil.jsonHeaders
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PerfilRepositoryTest {

    @Before
    fun setUp() {
        SessionManager.limparSessao()
    }

    @After
    fun tearDown() {
        SessionManager.limparSessao()
    }

    @Test
    fun `obterPerfil autenticado com 200 em GET paciente_me mapeia PacienteSessao para Paciente`() =
        runTest {
            var metodoCapturado: HttpMethod? = null
            var caminhoCapturado: String? = null
            val client = criarMockHttpClient { request ->
                metodoCapturado = request.method
                caminhoCapturado = request.url.encodedPath
                respond(
                    content = """
                        {
                          "id": 42,
                          "nome": "Maria Oliveira",
                          "cpf": "98765432100",
                          "dataNascimento": "20/08/1992",
                          "email": "maria@email.com",
                          "telefone": "(88) 98888-0000",
                          "endereco": "Rua Tabelião Enéas, 100\nCentro, Quixadá – CE"
                        }
                    """.trimIndent(),
                    status = HttpStatusCode.OK,
                    headers = jsonHeaders(),
                )
            }
            val sessionStore = FakeSessionStore(tokenInicial = "token-valido")
            val repository = PerfilRepositoryImpl(
                client = client,
                sessionStore = sessionStore,
                ioDispatcher = StandardTestDispatcher(testScheduler),
            )

            val resultado = repository.obterPerfil()

            assertEquals(HttpMethod.Get, metodoCapturado)
            assertEquals("/paciente/me", caminhoCapturado)
            assertEquals(0, sessionStore.limparSessaoCount)
            assertEquals(
                ApiResult.Sucesso(
                    Paciente(
                        nome = "Maria Oliveira",
                        cidade = "Quixadá – CE",
                        cpf = "98765432100",
                        dataNascimento = "20/08/1992",
                        email = "maria@email.com",
                        telefone = "(88) 98888-0000",
                        endereco = "Rua Tabelião Enéas, 100\nCentro, Quixadá – CE",
                    ),
                ),
                resultado,
            )
        }

    @Test
    fun `obterPerfil autenticado com 401 chama limparSessao e retorna Erro`() = runTest {
        val client = criarMockHttpClient {
            respond(
                content = """{"message":"Unauthorized"}""",
                status = HttpStatusCode.Unauthorized,
                headers = jsonHeaders(),
            )
        }
        val sessionStore = FakeSessionStore(tokenInicial = "token-expirado")
        val repository = PerfilRepositoryImpl(
            client = client,
            sessionStore = sessionStore,
            ioDispatcher = StandardTestDispatcher(testScheduler),
        )

        val resultado = repository.obterPerfil()

        assertTrue(resultado is ApiResult.Erro)
        val erro = resultado as ApiResult.Erro
        assertEquals(401, erro.statusCode)
        assertEquals("Sessão expirada. Faça login novamente.", erro.mensagem)
        assertEquals(1, sessionStore.limparSessaoCount)
        assertNull(sessionStore.tokenAtual())
    }

    @Test
    fun `obterPerfil autenticado com 500 retorna ApiResult Erro sem chamar limparSessao`() = runTest {
        val client = criarMockHttpClient {
            respond(
                content = """{"message":"Internal Server Error"}""",
                status = HttpStatusCode.InternalServerError,
                headers = jsonHeaders(),
            )
        }
        val sessionStore = FakeSessionStore(tokenInicial = "token-valido")
        val repository = PerfilRepositoryImpl(
            client = client,
            sessionStore = sessionStore,
            ioDispatcher = StandardTestDispatcher(testScheduler),
        )

        val resultado = repository.obterPerfil()

        assertTrue(resultado is ApiResult.Erro)
        val erro = resultado as ApiResult.Erro
        assertEquals(500, erro.statusCode)
        assertEquals(0, sessionStore.limparSessaoCount)
        assertEquals("token-valido", sessionStore.tokenAtual())
    }

    @Test
    fun `obterPerfil nao autenticado com SessionManager paciente preenchido retorna paciente em memoria sem chamar HTTP`() =
        runTest {
            val sessao = PacienteSessao(
                id = 7,
                nome = "Ana Costa",
                cpf = "11122233344",
                dataNascimento = "10/03/1990",
                email = "ana@email.com",
                telefone = "(88) 99999-1111",
                endereco = "Rua A, 10\nCentro, Quixadá – CE",
            )
            SessionManager.salvarSessao("token-em-memoria", sessao)

            var httpChamado = false
            val client = criarMockHttpClient {
                httpChamado = true
                respond("", HttpStatusCode.OK, jsonHeaders())
            }
            val sessionStore = FakeSessionStore(tokenInicial = null)
            val repository = PerfilRepositoryImpl(
                client = client,
                sessionStore = sessionStore,
                ioDispatcher = StandardTestDispatcher(testScheduler),
            )

            val resultado = repository.obterPerfil()

            assertFalse(httpChamado)
            assertEquals(0, sessionStore.limparSessaoCount)
            assertEquals(ApiResult.Sucesso(sessao.toPaciente()), resultado)
        }

    @Test
    fun `obterPerfil nao autenticado com sessao vazia retorna PacienteExemplo sem chamar HTTP`() =
        runTest {
            var httpChamado = false
            val client = criarMockHttpClient {
                httpChamado = true
                respond("", HttpStatusCode.OK, jsonHeaders())
            }
            val sessionStore = FakeSessionStore(tokenInicial = null)
            val repository = PerfilRepositoryImpl(
                client = client,
                sessionStore = sessionStore,
                ioDispatcher = StandardTestDispatcher(testScheduler),
            )

            val resultado = repository.obterPerfil()

            assertFalse(httpChamado)
            assertEquals(0, sessionStore.limparSessaoCount)
            assertEquals(ApiResult.Sucesso(PacienteExemplo), resultado)
        }
}
