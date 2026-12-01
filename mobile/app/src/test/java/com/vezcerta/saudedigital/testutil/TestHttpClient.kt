package com.vezcerta.saudedigital.testutil

import com.fasterxml.jackson.databind.DeserializationFeature
import com.vezcerta.saudedigital.network.PacienteSessao
import com.vezcerta.saudedigital.network.SessionStore
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.ContentType
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.content.OutgoingContent
import io.ktor.http.contentType
import io.ktor.http.headersOf
import io.ktor.serialization.jackson.jackson
import io.ktor.utils.io.ByteChannel
import io.ktor.utils.io.toByteArray
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

fun jsonHeaders(): Headers =
    headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())

suspend fun HttpRequestData.lerCorpoTexto(): String = when (val content = body) {
    is OutgoingContent.ByteArrayContent -> content.bytes().decodeToString()
    is OutgoingContent.ReadChannelContent -> content.readFrom().toByteArray().decodeToString()
    is OutgoingContent.WriteChannelContent -> coroutineScope {
        val channel = ByteChannel(autoFlush = true)
        launch {
            try {
                content.writeTo(channel)
            } finally {
                channel.close()
            }
        }
        channel.toByteArray().decodeToString()
    }
    is OutgoingContent.NoContent -> ""
    else -> error("Corpo inesperado: ${content::class.simpleName}")
}

fun criarMockHttpClient(
    handler: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData,
): HttpClient = HttpClient(MockEngine) {
    engine {
        addHandler(handler)
    }
    install(ContentNegotiation) {
        jackson {
            configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)
        }
    }
    expectSuccess = true
    defaultRequest {
        url("https://ubs-backend-90zn.onrender.com/")
        contentType(ContentType.Application.Json)
    }
}

class FakeSessionStore(
    tokenInicial: String? = null,
) : SessionStore {
    private var token: String? = tokenInicial
    var salvarSessaoCalls: Int = 0
        private set
    var limparSessaoCount: Int = 0
        private set
    var tokenSalvo: String? = null
        private set
    var pacienteSalvo: PacienteSessao? = null
        private set

    override fun salvarSessao(token: String, paciente: PacienteSessao) {
        salvarSessaoCalls++
        this.token = token
        this.tokenSalvo = token
        this.pacienteSalvo = paciente
    }

    override fun tokenAtual(): String? = token

    override fun estaAutenticado(): Boolean = !token.isNullOrBlank()

    override fun limparSessao() {
        limparSessaoCount++
        token = null
    }
}
