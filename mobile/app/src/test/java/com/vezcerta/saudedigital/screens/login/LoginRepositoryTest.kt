package com.vezcerta.saudedigital.screens.login

import com.fasterxml.jackson.databind.ObjectMapper
import com.vezcerta.saudedigital.network.PacienteSessao
import com.vezcerta.saudedigital.testutil.FakeSessionStore
import com.vezcerta.saudedigital.testutil.criarMockHttpClient
import com.vezcerta.saudedigital.testutil.jsonHeaders
import com.vezcerta.saudedigital.testutil.lerCorpoTexto
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.util.network.UnresolvedAddressException
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException

class LoginRepositoryTest {

    private val objectMapper = ObjectMapper()

    @Test
    fun `entrar envia POST para paciente login com corpo json e salva sessao em 200 OK`() = runTest {
        var metodoCapturado: HttpMethod? = null
        var pathCapturado: String? = null
        var bodyCapturado: String? = null

        val client = criarMockHttpClient { request ->
            metodoCapturado = request.method
            pathCapturado = request.url.encodedPath
            bodyCapturado = request.lerCorpoTexto()
            respond(
                content = """
                    {
                        "accessToken": "token-jwt-123",
                        "paciente": {
                            "id": 10,
                            "nome": "Maria Silva",
                            "cpf": "12345678901",
                            "email": "maria@exemplo.com"
                        }
                    }
                """.trimIndent(),
                status = HttpStatusCode.OK,
                headers = jsonHeaders(),
            )
        }
        val sessionStore = FakeSessionStore()
        val repository = LoginRepositoryImpl(
            client = client,
            sessionStore = sessionStore,
            ioDispatcher = StandardTestDispatcher(testScheduler),
        )

        val resultado = try {
            repository.entrar("maria@exemplo.com", "senha123")
        } finally {
            client.close()
        }

        assertEquals(HttpMethod.Post, metodoCapturado)
        assertEquals("/paciente/login", pathCapturado)

        val jsonBody = objectMapper.readTree(bodyCapturado)
        assertEquals("maria@exemplo.com", jsonBody["login"].asText())
        assertEquals("senha123", jsonBody["senha"].asText())

        val pacienteEsperado = PacienteSessao(
            id = 10,
            nome = "Maria Silva",
            cpf = "12345678901",
            email = "maria@exemplo.com",
        )
        assertTrue(resultado is LoginResult.Sucesso)
        val sucesso = resultado as LoginResult.Sucesso
        assertEquals("token-jwt-123", sucesso.response.accessToken)
        assertEquals(pacienteEsperado, sucesso.response.paciente)

        assertEquals(1, sessionStore.salvarSessaoCalls)
        assertEquals("token-jwt-123", sessionStore.tokenSalvo)
        assertEquals(pacienteEsperado, sessionStore.pacienteSalvo)
    }

    @Test
    fun `entrar retorna mensagem da API em 401 com ApiErrorResponse string sem salvar sessao`() = runTest {
        val client = criarMockHttpClient {
            respond(
                content = """{"message":"Credenciais incorretas","error":"Unauthorized","statusCode":401}""",
                status = HttpStatusCode.Unauthorized,
                headers = jsonHeaders(),
            )
        }
        val sessionStore = FakeSessionStore()
        val repository = LoginRepositoryImpl(
            client = client,
            sessionStore = sessionStore,
            ioDispatcher = StandardTestDispatcher(testScheduler),
        )

        val resultado = try {
            repository.entrar("maria@exemplo.com", "errada")
        } finally {
            client.close()
        }

        assertEquals(LoginResult.Erro("Credenciais incorretas"), resultado)
        assertEquals(0, sessionStore.salvarSessaoCalls)
    }

    @Test
    fun `entrar retorna mensagens concatenadas em 401 com ApiErrorResponse lista sem salvar sessao`() = runTest {
        val client = criarMockHttpClient {
            respond(
                content = """{"message":["Login inválido","Senha incorreta"],"error":"Unauthorized","statusCode":401}""",
                status = HttpStatusCode.Unauthorized,
                headers = jsonHeaders(),
            )
        }
        val sessionStore = FakeSessionStore()
        val repository = LoginRepositoryImpl(
            client = client,
            sessionStore = sessionStore,
            ioDispatcher = StandardTestDispatcher(testScheduler),
        )

        val resultado = try {
            repository.entrar("maria@exemplo.com", "errada")
        } finally {
            client.close()
        }

        assertEquals(LoginResult.Erro("Login inválido\nSenha incorreta"), resultado)
        assertEquals(0, sessionStore.salvarSessaoCalls)
    }

    @Test
    fun `entrar usa fallback em 401 sem corpo json e nao salva sessao`() = runTest {
        val client = criarMockHttpClient {
            respond(
                content = "Unauthorized",
                status = HttpStatusCode.Unauthorized,
                headers = headersOf(HttpHeaders.ContentType, ContentType.Text.Plain.toString()),
            )
        }
        val sessionStore = FakeSessionStore()
        val repository = LoginRepositoryImpl(
            client = client,
            sessionStore = sessionStore,
            ioDispatcher = StandardTestDispatcher(testScheduler),
        )

        val resultado = try {
            repository.entrar("maria@exemplo.com", "errada")
        } finally {
            client.close()
        }

        assertEquals(LoginResult.Erro("E-mail/CPF ou senha inválidos."), resultado)
        assertEquals(0, sessionStore.salvarSessaoCalls)
    }

    @Test
    fun `entrar usa fallback em 400 sem corpo json e nao salva sessao`() = runTest {
        val client = criarMockHttpClient {
            respond(
                content = "Bad Request",
                status = HttpStatusCode.BadRequest,
                headers = headersOf(HttpHeaders.ContentType, ContentType.Text.Plain.toString()),
            )
        }
        val sessionStore = FakeSessionStore()
        val repository = LoginRepositoryImpl(
            client = client,
            sessionStore = sessionStore,
            ioDispatcher = StandardTestDispatcher(testScheduler),
        )

        val resultado = try {
            repository.entrar("maria@exemplo.com", "123456")
        } finally {
            client.close()
        }

        assertEquals(
            LoginResult.Erro("Dados inválidos. Verifique as informações e tente novamente."),
            resultado,
        )
        assertEquals(0, sessionStore.salvarSessaoCalls)
    }

    @Test
    fun `entrar retorna servidor indisponivel em HTTP 500`() = runTest {
        val client = criarMockHttpClient {
            respond(
                content = "Internal Server Error",
                status = HttpStatusCode.InternalServerError,
            )
        }
        val sessionStore = FakeSessionStore()
        val repository = LoginRepositoryImpl(
            client = client,
            sessionStore = sessionStore,
            ioDispatcher = StandardTestDispatcher(testScheduler),
        )

        val resultado = try {
            repository.entrar("maria@exemplo.com", "123456")
        } finally {
            client.close()
        }

        assertEquals(
            LoginResult.Erro("Servidor indisponível no momento. Tente novamente em instantes."),
            resultado,
        )
        assertEquals(0, sessionStore.salvarSessaoCalls)
    }

    @Test
    fun `entrar retorna mensagem de timeout em HttpRequestTimeoutException`() = runTest {
        val client = criarMockHttpClient {
            throw HttpRequestTimeoutException("https://ubs-backend-90zn.onrender.com/paciente/login", 60_000L)
        }
        val sessionStore = FakeSessionStore()
        val repository = LoginRepositoryImpl(
            client = client,
            sessionStore = sessionStore,
            ioDispatcher = StandardTestDispatcher(testScheduler),
        )

        val resultado = try {
            repository.entrar("maria@exemplo.com", "123456")
        } finally {
            client.close()
        }

        assertEquals(
            LoginResult.Erro("O servidor demorou para responder. Verifique sua conexão e tente novamente."),
            resultado,
        )
        assertEquals(0, sessionStore.salvarSessaoCalls)
    }

    @Test
    fun `entrar retorna erro de rede em UnresolvedAddressException`() = runTest {
        val client = criarMockHttpClient {
            throw UnresolvedAddressException()
        }
        val sessionStore = FakeSessionStore()
        val repository = LoginRepositoryImpl(
            client = client,
            sessionStore = sessionStore,
            ioDispatcher = StandardTestDispatcher(testScheduler),
        )

        val resultado = try {
            repository.entrar("maria@exemplo.com", "123456")
        } finally {
            client.close()
        }

        assertEquals(
            LoginResult.Erro("Sem conexão com a internet. Verifique sua rede e tente novamente."),
            resultado,
        )
        assertEquals(0, sessionStore.salvarSessaoCalls)
    }

    @Test
    fun `entrar retorna erro de rede em IOException`() = runTest {
        val client = criarMockHttpClient {
            throw IOException("falha de socket")
        }
        val sessionStore = FakeSessionStore()
        val repository = LoginRepositoryImpl(
            client = client,
            sessionStore = sessionStore,
            ioDispatcher = StandardTestDispatcher(testScheduler),
        )

        val resultado = try {
            repository.entrar("maria@exemplo.com", "123456")
        } finally {
            client.close()
        }

        assertEquals(
            LoginResult.Erro("Sem conexão com a internet. Verifique sua rede e tente novamente."),
            resultado,
        )
        assertEquals(0, sessionStore.salvarSessaoCalls)
    }

    @Test
    fun `entrar retorna erro generico em Exception inesperada`() = runTest {
        val client = criarMockHttpClient {
            throw IllegalStateException("falha inesperada")
        }
        val sessionStore = FakeSessionStore()
        val repository = LoginRepositoryImpl(
            client = client,
            sessionStore = sessionStore,
            ioDispatcher = StandardTestDispatcher(testScheduler),
        )

        val resultado = try {
            repository.entrar("maria@exemplo.com", "123456")
        } finally {
            client.close()
        }

        assertEquals(
            LoginResult.Erro("Não foi possível realizar o login. Tente novamente."),
            resultado,
        )
        assertEquals(0, sessionStore.salvarSessaoCalls)
    }

    @Test
    fun `entrar relanca CancellationException`() = runTest {
        val client = criarMockHttpClient {
            throw CancellationException("requisicao cancelada")
        }
        val sessionStore = FakeSessionStore()
        val repository = LoginRepositoryImpl(
            client = client,
            sessionStore = sessionStore,
            ioDispatcher = StandardTestDispatcher(testScheduler),
        )

        try {
            repository.entrar("maria@exemplo.com", "123456")
            fail("Era esperado que CancellationException fosse relançada")
        } catch (e: CancellationException) {
            assertEquals("requisicao cancelada", e.message)
        } finally {
            client.close()
        }

        assertEquals(0, sessionStore.salvarSessaoCalls)
    }
}
