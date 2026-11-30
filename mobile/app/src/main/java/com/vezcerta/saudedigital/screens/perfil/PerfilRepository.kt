package com.vezcerta.saudedigital.screens.perfil

import com.vezcerta.saudedigital.network.ApiClient
import com.vezcerta.saudedigital.network.PacienteSessao
import com.vezcerta.saudedigital.network.SessionManager
import com.vezcerta.saudedigital.network.SessionStore
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.plugins.ServerResponseException
import io.ktor.client.request.get
import io.ktor.http.HttpStatusCode
import io.ktor.util.network.UnresolvedAddressException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException

interface PerfilRepository {
    suspend fun obterPerfil(): Paciente
}

class PerfilRepositoryImpl(
    private val client: HttpClient = ApiClient.httpClient,
    private val sessionStore: SessionStore = SessionManager,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : PerfilRepository {

    override suspend fun obterPerfil(): Paciente = withContext(ioDispatcher) {
        try {
            if (sessionStore.estaAutenticado()) {
                client.get("paciente/me").body<PacienteSessao>().toPaciente()
            } else {
                SessionManager.paciente.value?.toPaciente() ?: PacienteExemplo
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: ClientRequestException) {
            val mensagem = if (e.response.status == HttpStatusCode.Unauthorized) {
                "Sessão expirada. Faça login novamente."
            } else {
                "Não foi possível carregar os dados do perfil."
            }
            throw IllegalStateException(mensagem, e)
        } catch (e: ServerResponseException) {
            throw IllegalStateException(
                "Servidor indisponível no momento. Tente novamente em instantes.",
                e,
            )
        } catch (e: HttpRequestTimeoutException) {
            throw IllegalStateException(
                "O servidor demorou para responder. Verifique sua conexão e tente novamente.",
                e,
            )
        } catch (e: UnresolvedAddressException) {
            throw IllegalStateException(
                "Sem conexão com a internet. Verifique sua rede e tente novamente.",
                e,
            )
        } catch (e: IOException) {
            throw IllegalStateException(
                "Sem conexão com a internet. Verifique sua rede e tente novamente.",
                e,
            )
        }
    }
}

internal fun PacienteSessao.toPaciente(): Paciente = Paciente(
    nome = nome.trim().ifBlank { "Paciente" },
    cidade = extrairCidade(endereco),
    cpf = cpf?.takeIf { it.isNotBlank() } ?: "***.***.***-**",
    dataNascimento = dataNascimento?.takeIf { it.isNotBlank() } ?: "Não informado",
    email = email?.takeIf { it.isNotBlank() } ?: "Não informado",
    telefone = telefone?.takeIf { it.isNotBlank() } ?: "Não informado",
    endereco = endereco?.takeIf { it.isNotBlank() } ?: "Não informado",
)

internal fun extrairCidade(endereco: String?): String {
    if (endereco.isNullOrBlank()) return "Quixadá – CE"
    val ultimaLinha = endereco.lines()
        .map { it.trim() }
        .lastOrNull { it.isNotEmpty() }
        ?: return "Quixadá – CE"
    val candidato = if ("," in ultimaLinha) {
        ultimaLinha.substringAfterLast(",").trim()
    } else {
        ultimaLinha
    }
    return if (candidato.isNotBlank() && candidato.any { it.isLetter() }) {
        candidato
    } else {
        "Quixadá – CE"
    }
}
