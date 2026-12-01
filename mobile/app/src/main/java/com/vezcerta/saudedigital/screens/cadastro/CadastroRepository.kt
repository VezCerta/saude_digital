package com.vezcerta.saudedigital.screens.cadastro

import com.vezcerta.saudedigital.network.ApiClient
import com.vezcerta.saudedigital.screens.login.ApiErrorResponse
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.plugins.ServerResponseException
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.HttpStatusCode
import io.ktor.util.network.UnresolvedAddressException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException

interface CadastroRepository {
    suspend fun cadastrar(dados: CadastroDados): CadastroResult
}

class CadastroRepositoryImpl(
    private val client: HttpClient = ApiClient.httpClient,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : CadastroRepository {

    override suspend fun cadastrar(dados: CadastroDados): CadastroResult =
        withContext(ioDispatcher) {
            try {
                client.post("pacientes") {
                    setBody(dados.toRequest())
                }
                CadastroResult.Sucesso
            } catch (e: CancellationException) {
                throw e
            } catch (e: ClientRequestException) {
                val mensagemApi = runCatching {
                    e.response.body<ApiErrorResponse>().mensagemLegivel()
                }.getOrNull()

                val fallback = when (e.response.status) {
                    HttpStatusCode.Conflict ->
                        "CPF, e-mail ou Cartão SUS já cadastrado."
                    HttpStatusCode.BadRequest ->
                        "Dados inválidos. Verifique as informações e tente novamente."
                    else ->
                        "Não foi possível concluir o cadastro. Verifique os dados e tente novamente."
                }
                CadastroResult.Erro(mensagemApi ?: fallback)
            } catch (_: ServerResponseException) {
                CadastroResult.Erro("Servidor indisponível no momento. Tente novamente em instantes.")
            } catch (_: HttpRequestTimeoutException) {
                CadastroResult.Erro("O servidor demorou para responder. Verifique sua conexão e tente novamente.")
            } catch (_: UnresolvedAddressException) {
                CadastroResult.Erro("Sem conexão com a internet. Verifique sua rede e tente novamente.")
            } catch (_: IOException) {
                CadastroResult.Erro("Sem conexão com a internet. Verifique sua rede e tente novamente.")
            } catch (_: Exception) {
                CadastroResult.Erro("Não foi possível concluir o cadastro. Tente novamente.")
            }
        }
}
