package com.vezcerta.saudedigital.screens.perfil

import com.vezcerta.saudedigital.network.ApiClient
import com.vezcerta.saudedigital.network.ApiInterceptor
import com.vezcerta.saudedigital.network.ApiResult
import com.vezcerta.saudedigital.network.PacienteSessao
import com.vezcerta.saudedigital.network.SessionManager
import com.vezcerta.saudedigital.network.SessionStore
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

interface PerfilRepository {
    suspend fun obterPerfil(): ApiResult<Paciente>
}

class PerfilRepositoryImpl(
    private val client: HttpClient = ApiClient.httpClient,
    private val sessionStore: SessionStore = SessionManager,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : PerfilRepository {

    override suspend fun obterPerfil(): ApiResult<Paciente> = withContext(ioDispatcher) {
        val resultado = ApiInterceptor.executar(
            mensagemErroPadrao = "Não foi possível carregar os dados do perfil.",
        ) {
            if (sessionStore.estaAutenticado()) {
                client.get("paciente/me").body<PacienteSessao>().toPaciente()
            } else {
                SessionManager.paciente.value?.toPaciente() ?: PacienteExemplo
            }
        }
        if (resultado is ApiResult.Erro && resultado.statusCode == 401) {
            sessionStore.limparSessao()
        }
        resultado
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
