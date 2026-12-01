package com.vezcerta.saudedigital.network

import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.plugins.ServerResponseException
import io.ktor.http.HttpStatusCode
import io.ktor.util.network.UnresolvedAddressException
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException

sealed interface ApiResult<out T> {
    data class Sucesso<T>(val dados: T) : ApiResult<T>
    data class Erro(
        val mensagem: String,
        val statusCode: Int? = null,
        val causa: Throwable? = null,
    ) : ApiResult<Nothing>
}

object ApiInterceptor {

    suspend fun <T> executar(
        mensagemErroPadrao: String = "Não foi possível concluir a solicitação. Tente novamente.",
        mensagemErroCliente: (HttpStatusCode) -> String = { status ->
            if (status == HttpStatusCode.Unauthorized) {
                "Sessão expirada. Faça login novamente."
            } else {
                mensagemErroPadrao
            }
        },
        requisicao: suspend () -> T,
    ): ApiResult<T> = try {
        ApiResult.Sucesso(requisicao())
    } catch (e: CancellationException) {
        throw e
    } catch (e: ClientRequestException) {
        ApiResult.Erro(
            mensagem = mensagemErroCliente(e.response.status),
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
            mensagem = mensagemErroPadrao,
            causa = e,
        )
    }
}
