package com.vezcerta.saudedigital.screens.unidades

interface UnidadesRepository {
    suspend fun obterUnidade(): UnidadeSaude
}

class UnidadesRepositoryImpl : UnidadesRepository {

    override suspend fun obterUnidade(): UnidadeSaude {
        // TODO: buscar unidade do backend quando disponível
        return UnidadeSaude(
            nome = "UBS Centro",
            cidade = "Quixadá-CE",
            ruaENumero = "Rua Epitácio Pessoa, 1111",
            bairro = "Centro",
            latitude = -5.199216261062459,
            longitude = -39.29487487356034,
        )
    }
}
