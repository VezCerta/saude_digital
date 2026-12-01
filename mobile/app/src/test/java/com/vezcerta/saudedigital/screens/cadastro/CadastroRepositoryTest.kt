package com.vezcerta.saudedigital.screens.cadastro

import com.fasterxml.jackson.databind.ObjectMapper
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
import org.junit.Assert.assertFalse
import org.junit.Assert.fail
import org.junit.Test
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException

class CadastroRepositoryTest {

    private val objectMapper = ObjectMapper()

    private val dadosExemplo = CadastroDados(
        nome = "Maria da Silva",
        cpf = "12345678901",
        cartaoSus = "123456789012345",
        email = "maria@exemplo.com",
        senha = "senha123",
    )

    @Test
    fun `cadastrar envia POST para pacientes mapeando cpf para identificador e retorna Sucesso em 201`() =
        runTest {
            var metodoCapturado: HttpMethod? = null
            var pathCapturado: String? = null
            var bodyCapturado: String? = null

            val client = criarMockHttpClient { request ->
                metodoCapturado = request.method
                pathCapturado = request.url.encodedPath
                bodyCapturado = request.lerCorpoTexto()
                respond(
                    content = """{"id":1}""",
                    status = HttpStatusCode.Created,
                    headers = jsonHeaders(),
                )
            }
            val repository = CadastroRepositoryImpl(
                client = client,
                ioDispatcher = StandardTestDispatcher(testScheduler),
            )

            val resultado = try {
                repository.cadastrar(dadosExemplo)
            } finally {
                client.close()
            }

            assertEquals(HttpMethod.Post, metodoCapturado)
            assertEquals("/pacientes", pathCapturado)

            val jsonBody = objectMapper.readTree(bodyCapturado)
            assertEquals("Maria da Silva", jsonBody["nome"].asText())
            assertEquals("12345678901", jsonBody["identificador"].asText())
            assertFalse(jsonBody.has("cpf"))
            assertEquals("123456789012345", jsonBody["cartaoSus"].asText())
            assertEquals("maria@exemplo.com", jsonBody["email"].asText())
            assertEquals("senha123", jsonBody["senha"].asText())

            assertEquals(CadastroResult.Sucesso, resultado)
        }

    @Test
    fun `cadastrar retorna mensagem da API em 409 com ApiErrorResponse`() = runTest {
        val client = criarMockHttpClient {
            respond(
                content = """{"message":"E-mail já cadastrado no sistema.","error":"Conflict","statusCode":409}""",
                status = HttpStatusCode.Conflict,
                headers = jsonHeaders(),
            )
        }
        val repository = CadastroRepositoryImpl(
            client = client,
            ioDispatcher = StandardTestDispatcher(testScheduler),
        )

        val resultado = try {
            repository.cadastrar(dadosExemplo)
        } finally {
            client.close()
        }

        assertEquals(CadastroResult.Erro("E-mail já cadastrado no sistema."), resultado)
    }

    @Test
    fun `cadastrar retorna mensagens concatenadas em 409 com ApiErrorResponse lista`() = runTest {
        val client = criarMockHttpClient {
            respond(
                content = """{"message":["CPF já cadastrado","E-mail já cadastrado"],"error":"Conflict","statusCode":409}""",
                status = HttpStatusCode.Conflict,
                headers = jsonHeaders(),
            )
        }
        val repository = CadastroRepositoryImpl(
            client = client,
            ioDispatcher = StandardTestDispatcher(testScheduler),
        )

        val resultado = try {
            repository.cadastrar(dadosExemplo)
        } finally {
            client.close()
        }

        assertEquals(CadastroResult.Erro("CPF já cadastrado\nE-mail já cadastrado"), resultado)
    }

    @Test
    fun `cadastrar usa fallback em 409 sem corpo json`() = runTest {
        val client = criarMockHttpClient {
            respond(
                content = "Conflict",
                status = HttpStatusCode.Conflict,
                headers = headersOf(HttpHeaders.ContentType, ContentType.Text.Plain.toString()),
            )
        }
        val repository = CadastroRepositoryImpl(
            client = client,
            ioDispatcher = StandardTestDispatcher(testScheduler),
        )

        val resultado = try {
            repository.cadastrar(dadosExemplo)
        } finally {
            client.close()
        }

        assertEquals(CadastroResult.Erro("CPF, e-mail ou Cartão SUS já cadastrado."), resultado)
    }

    @Test
    fun `cadastrar usa fallback em 400 sem corpo json`() = runTest {
        val client = criarMockHttpClient {
            respond(
                content = "Bad Request",
                status = HttpStatusCode.BadRequest,
                headers = headersOf(HttpHeaders.ContentType, ContentType.Text.Plain.toString()),
            )
        }
        val repository = CadastroRepositoryImpl(
            client = client,
            ioDispatcher = StandardTestDispatcher(testScheduler),
        )

        val resultado = try {
            repository.cadastrar(dadosExemplo)
        } finally {
            client.close()
        }

        assertEquals(
            CadastroResult.Erro("Dados inválidos. Verifique as informações e tente novamente."),
            resultado,
        )
    }

    @Test
    fun `cadastrar usa fallback em 422 sem corpo json`() = runTest {
        val client = criarMockHttpClient {
            respond(
                content = "Unprocessable Entity",
                status = HttpStatusCode.UnprocessableEntity,
                headers = headersOf(HttpHeaders.ContentType, ContentType.Text.Plain.toString()),
            )
        }
        val repository = CadastroRepositoryImpl(
            client = client,
            ioDispatcher = StandardTestDispatcher(testScheduler),
        )

        val resultado = try {
            repository.cadastrar(dadosExemplo)
        } finally {
            client.close()
        }

        assertEquals(
            CadastroResult.Erro("Não foi possível concluir o cadastro. Verifique os dados e tente novamente."),
            resultado,
        )
    }

    @Test
    fun `cadastrar retorna servidor indisponivel em HTTP 500`() = runTest {
        val client = criarMockHttpClient {
            respond(
                content = "Internal Server Error",
                status = HttpStatusCode.InternalServerError,
            )
        }
        val repository = CadastroRepositoryImpl(
            client = client,
            ioDispatcher = StandardTestDispatcher(testScheduler),
        )

        val resultado = try {
            repository.cadastrar(dadosExemplo)
        } finally {
            client.close()
        }

        assertEquals(
            CadastroResult.Erro("Servidor indisponível no momento. Tente novamente em instantes."),
            resultado,
        )
    }

    @Test
    fun `cadastrar retorna mensagem de timeout em HttpRequestTimeoutException`() = runTest {
        val client = criarMockHttpClient {
            throw HttpRequestTimeoutException("https://ubs-backend-90zn.onrender.com/pacientes", 60_000L)
        }
        val repository = CadastroRepositoryImpl(
            client = client,
            ioDispatcher = StandardTestDispatcher(testScheduler),
        )

        val resultado = try {
            repository.cadastrar(dadosExemplo)
        } finally {
            client.close()
        }

        assertEquals(
            CadastroResult.Erro("O servidor demorou para responder. Verifique sua conexão e tente novamente."),
            resultado,
        )
    }

    @Test
    fun `cadastrar retorna erro de rede em UnresolvedAddressException`() = runTest {
        val client = criarMockHttpClient {
            throw UnresolvedAddressException()
        }
        val repository = CadastroRepositoryImpl(
            client = client,
            ioDispatcher = StandardTestDispatcher(testScheduler),
        )

        val resultado = try {
            repository.cadastrar(dadosExemplo)
        } finally {
            client.close()
        }

        assertEquals(
            CadastroResult.Erro("Sem conexão com a internet. Verifique sua rede e tente novamente."),
            resultado,
        )
    }

    @Test
    fun `cadastrar retorna erro de rede em IOException`() = runTest {
        val client = criarMockHttpClient {
            throw IOException("falha de rede")
        }
        val repository = CadastroRepositoryImpl(
            client = client,
            ioDispatcher = StandardTestDispatcher(testScheduler),
        )

        val resultado = try {
            repository.cadastrar(dadosExemplo)
        } finally {
            client.close()
        }

        assertEquals(
            CadastroResult.Erro("Sem conexão com a internet. Verifique sua rede e tente novamente."),
            resultado,
        )
    }

    @Test
    fun `cadastrar retorna erro generico em Exception inesperada`() = runTest {
        val client = criarMockHttpClient {
            throw IllegalStateException("erro inesperado")
        }
        val repository = CadastroRepositoryImpl(
            client = client,
            ioDispatcher = StandardTestDispatcher(testScheduler),
        )

        val resultado = try {
            repository.cadastrar(dadosExemplo)
        } finally {
            client.close()
        }

        assertEquals(
            CadastroResult.Erro("Não foi possível concluir o cadastro. Tente novamente."),
            resultado,
        )
    }

    @Test
    fun `cadastrar relanca CancellationException`() = runTest {
        val client = criarMockHttpClient {
            throw CancellationException("requisicao cancelada")
        }
        val repository = CadastroRepositoryImpl(
            client = client,
            ioDispatcher = StandardTestDispatcher(testScheduler),
        )

        try {
            repository.cadastrar(dadosExemplo)
            fail("Era esperado que CancellationException fosse relançada")
        } catch (e: CancellationException) {
            assertEquals("requisicao cancelada", e.message)
        } finally {
            client.close()
        }
    }
}
