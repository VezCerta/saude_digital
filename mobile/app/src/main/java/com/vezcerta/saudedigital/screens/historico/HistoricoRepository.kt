package com.vezcerta.saudedigital.screens.historico

import com.vezcerta.saudedigital.network.ApiClient
import com.vezcerta.saudedigital.network.ApiInterceptor
import com.vezcerta.saudedigital.network.ApiResult
import com.vezcerta.saudedigital.network.SessionManager
import com.vezcerta.saudedigital.network.SessionStore
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

interface HistoricoRepository {
    suspend fun obterHistorico(): ApiResult<List<ConsultaHistoricoItem>>
}

class HistoricoRepositoryImpl(
    private val client: HttpClient = ApiClient.httpClient,
    private val sessionStore: SessionStore = SessionManager,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : HistoricoRepository {

    override suspend fun obterHistorico(): ApiResult<List<ConsultaHistoricoItem>> =
        withContext(ioDispatcher) {
            val resultado = ApiInterceptor.executar(
                mensagemErroPadrao = "Não foi possível carregar o histórico de consultas.",
            ) {
                client.get("paciente/consultas")
                    .body<HistoricoResponseDto>()
                    .consultas
                    .map { it.toItem() }
            }
            if (resultado is ApiResult.Erro && resultado.statusCode == 401) {
                sessionStore.limparSessao()
            }
            resultado
        }
}
