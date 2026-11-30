package com.vezcerta.saudedigital.screens.fila

import com.vezcerta.saudedigital.network.ApiClient
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

interface FilaRepository {
    suspend fun obterProfissionais(): Map<String, String>
    suspend fun obterFila(chave: String): List<PacienteFila>
}

class FilaRepositoryImpl(
    private val client: HttpClient = ApiClient.httpClient,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : FilaRepository {

    override suspend fun obterProfissionais(): Map<String, String> =
        withContext(ioDispatcher) {
            client.get("/fila/profissionais").body()
        }

    override suspend fun obterFila(chave: String): List<PacienteFila> =
        withContext(ioDispatcher) {
            client.get("/fila?profissionalId=$chave").body()
        }
}
