package com.vezcerta.saudedigital.screens.unidades

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class UnidadesViewModelTest {

    @Test
    fun `toInfoItems retorna pares formatados de cidade, rua e bairro`() {
        val unidade = UnidadeSaude(
            nome = "UBS Centro",
            cidade = "Quixadá-CE",
            ruaENumero = "Rua Epitácio Pessoa, 1111",
            bairro = "Centro",
            latitude = -4.968644558143433,
            longitude = -39.01317093062767,
        )

        val items = unidade.toInfoItems()

        assertEquals(
            listOf(
                "Cidade" to "Quixadá-CE",
                "Rua e Nº" to "Rua Epitácio Pessoa, 1111",
                "Bairro" to "Centro",
            ),
            items,
        )
    }

    @Test
    fun `repository padrao retorna UBS Centro com coordenadas esperadas`() = runBlocking {
        val repository = UnidadesRepositoryImpl()

        val unidade = repository.obterUnidade()

        assertEquals("UBS Centro", unidade.nome)
        assertEquals("Quixadá-CE", unidade.cidade)
        assertEquals("Rua Epitácio Pessoa, 1111", unidade.ruaENumero)
        assertEquals("Centro", unidade.bairro)
        assertEquals(-4.968644558143433, unidade.latitude, 1e-9)
        assertEquals(-39.01317093062767, unidade.longitude, 1e-9)
    }
}
