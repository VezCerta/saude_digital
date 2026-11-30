package com.vezcerta.saudedigital.screens.cadastro

interface CadastroRepository {
    suspend fun cadastrar(dados: CadastroDados): CadastroResult
}

class CadastroRepositoryImpl : CadastroRepository {
    override suspend fun cadastrar(dados: CadastroDados): CadastroResult {
        // TODO: integrar com endpoint de cadastro no backend quando disponível
        return CadastroResult.Sucesso
    }
}
