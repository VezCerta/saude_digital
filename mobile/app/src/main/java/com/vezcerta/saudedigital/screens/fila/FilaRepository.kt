package com.vezcerta.saudedigital.screens.fila

import com.vezcerta.saudedigital.network.ApiClient
import com.vezcerta.saudedigital.network.ApiResult
import com.vezcerta.saudedigital.network.SessionManager
import com.vezcerta.saudedigital.network.SessionStore
import com.vezcerta.saudedigital.screens.login.ApiErrorResponse
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.plugins.ServerResponseException
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.HttpStatusCode
import io.ktor.util.network.UnresolvedAddressException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException

interface FilaRepository {
    suspend fun obterProfissionais(): ApiResult<List<ProfissionalFilaDto>>
    suspend fun obterFila(profissionalId: Int? = null): ApiResult<FilaResponseDto>
    suspend fun obterEstimativa(profissionalId: Int? = null): ApiResult<EstimativaResponseDto>
    suspend fun solicitarCancelamento(profissionalId: Int? = null): ApiResult<CancelamentoResponseDto>
}

class FilaRepositoryImpl(
    private val client: HttpClient = ApiClient.httpClient,
    private val sessionStore: SessionStore = SessionManager,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : FilaRepository {

    override suspend fun obterProfissionais(): ApiResult<List<ProfissionalFilaDto>> =
        executarRequisicao(
            mensagemPadrao = "Não foi possível carregar as filas. Tente novamente.",
        ) {
            client.get("paciente/profissionais").body()
        }

    override suspend fun obterFila(profissionalId: Int?): ApiResult<FilaResponseDto> =
        executarRequisicao(
            mensagemPadrao = "Não foi possível carregar a fila. Tente novamente.",
        ) {
            client.get("paciente/fila") {
                url {
                    if (profissionalId != null) {
                        parameters.append("profissionalId", profissionalId.toString())
                    }
                }
            }.body()
        }

    override suspend fun obterEstimativa(profissionalId: Int?): ApiResult<EstimativaResponseDto> =
        executarRequisicao(
            mensagemPadrao = "Não foi possível carregar a estimativa. Tente novamente.",
        ) {
            client.get("paciente/estimativa") {
                url {
                    if (profissionalId != null) {
                        parameters.append("profissionalId", profissionalId.toString())
                    }
                }
            }.body()
        }

    override suspend fun solicitarCancelamento(profissionalId: Int?): ApiResult<CancelamentoResponseDto> =
        executarRequisicao(
            mensagemPadrao = "Não foi possível solicitar o cancelamento. Tente novamente.",
        ) {
            client.post("paciente/cancelamento") {
                setBody(CancelamentoRequest(profissionalId))
            }.body()
        }

    private suspend fun <T> executarRequisicao(
        mensagemPadrao: String,
        requisicao: suspend () -> T,
    ): ApiResult<T> = withContext(ioDispatcher) {
        try {
            ApiResult.Sucesso(requisicao())
        } catch (e: CancellationException) {
            throw e
        } catch (e: ClientRequestException) {
            if (e.response.status == HttpStatusCode.Unauthorized) {
                sessionStore.limparSessao()
            }
            val mensagemApi = runCatching {
                e.response.body<ApiErrorResponse>().mensagemLegivel()
            }.getOrNull()

            val fallback = if (e.response.status == HttpStatusCode.Unauthorized) {
                "Sessão expirada. Faça login novamente."
            } else {
                mensagemPadrao
            }

            ApiResult.Erro(
                mensagem = mensagemApi ?: fallback,
                statusCode = e.response.status.value,
                causa = e,
            )
        } catch (e: ServerResponseException) {
            ApiResult.Erro(
                mensagem = "Servidor indisponível no momento. Tente novamente em instantes.",
                statusCode = e.response.status.value,
                causa = e,
            )
        } catch (e: HttpRequestTimeoutException) {
            ApiResult.Erro(
                mensagem = "O servidor demorou para responder. Verifique sua conexão e tente novamente.",
                causa = e,
            )
        } catch (e: UnresolvedAddressException) {
            ApiResult.Erro(
                mensagem = "Sem conexão com a internet. Verifique sua rede e tente novamente.",
                causa = e,
            )
        } catch (e: IOException) {
            ApiResult.Erro(
                mensagem = "Sem conexão com a internet. Verifique sua rede e tente novamente.",
                causa = e,
            )
        } catch (e: Exception) {
            ApiResult.Erro(
                mensagem = mensagemPadrao,
                causa = e,
            )
        }
    }
}
