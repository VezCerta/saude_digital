package com.vezcerta.saudedigital.screens.login

import com.vezcerta.saudedigital.network.ApiClient
import com.vezcerta.saudedigital.network.SessionManager
import com.vezcerta.saudedigital.network.SessionStore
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

interface LoginRepository {
    suspend fun entrar(login: String, senha: String): LoginResult
}

class LoginRepositoryImpl(
    private val client: HttpClient = ApiClient.httpClient,
    private val sessionStore: SessionStore = SessionManager,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : LoginRepository {

    override suspend fun entrar(login: String, senha: String): LoginResult =
        withContext(ioDispatcher) {
            try {
                val response = client.post("paciente/login") {
                    setBody(LoginRequest(login = login, senha = senha))
                }.body<LoginResponse>()

                sessionStore.salvarSessao(
                    token = response.accessToken,
                    paciente = response.paciente,
                )
                LoginResult.Sucesso(response)
            } catch (e: CancellationException) {
                throw e
            } catch (e: ClientRequestException) {
                val mensagemApi = runCatching {
                    e.response.body<ApiErrorResponse>().mensagemLegivel()
                }.getOrNull()

                val fallback = if (e.response.status == HttpStatusCode.Unauthorized) {
                    "E-mail/CPF ou senha inválidos."
                } else {
                    "Dados inválidos. Verifique as informações e tente novamente."
                }
                LoginResult.Erro(mensagemApi ?: fallback)
            } catch (_: ServerResponseException) {
                LoginResult.Erro("Servidor indisponível no momento. Tente novamente em instantes.")
            } catch (_: HttpRequestTimeoutException) {
                LoginResult.Erro("O servidor demorou para responder. Verifique sua conexão e tente novamente.")
            } catch (_: UnresolvedAddressException) {
                LoginResult.Erro("Sem conexão com a internet. Verifique sua rede e tente novamente.")
            } catch (_: IOException) {
                LoginResult.Erro("Sem conexão com a internet. Verifique sua rede e tente novamente.")
            } catch (_: Exception) {
                LoginResult.Erro("Não foi possível realizar o login. Tente novamente.")
            }
        }
}
