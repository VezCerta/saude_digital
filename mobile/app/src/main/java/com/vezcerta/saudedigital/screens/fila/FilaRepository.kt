package com.vezcerta.saudedigital.screens.fila

import com.vezcerta.saudedigital.network.ApiClient
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get

class FilaRepository(
    private val client: HttpClient = ApiClient.httpClient,
) {
    suspend fun obterProfissionais(): Map<String, String> {
        return client.get("/fila/profissionais").body()
    }

    suspend fun obterFila(chave: String): List<PacienteFila> {
        return client.get("/fila?profissionalId=$chave").body()
    }
}