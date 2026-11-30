package com.vezcerta.saudedigital.screens.fila

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FilaViewModelTest {

    private class FakeFilaRepository(
        private val profissionais: Map<String, String> = emptyMap(),
        private val filasPorChave: Map<String, List<PacienteFila>> = emptyMap(),
        private val erroAoCarregar: Throwable? = null,
    ) : FilaRepository {

        override suspend fun obterProfissionais(): Map<String, String> {
            erroAoCarregar?.let { throw it }
            return profissionais
        }

        override suspend fun obterFila(chave: String): List<PacienteFila> {
            erroAoCarregar?.let { throw it }
            return filasPorChave[chave].orEmpty()
        }
    }

    @Test
    fun `estado inicial possui valores padrao vazios`() {
        val state = FilaUiState()

        assertTrue(state.abas.isEmpty())
        assertEquals(0, state.selectedTabIndex)
        assertTrue(state.fila.isEmpty())
        assertFalse(state.carregando)
        assertNull(state.erro)
        assertTrue(state.nomesAbas.isEmpty())
        assertEquals("", state.profissionalAtual)
    }

    @Test
    fun `nomesAbas e profissionalAtual refletem mapa de abas e indice selecionado`() {
        val state = FilaUiState(
            abas = linkedMapOf(
                "1" to "Dr. João Silva",
                "2" to "Dra. Maria Souza",
                "3" to "Dr. Pedro Alves",
            ),
            selectedTabIndex = 1,
        )

        assertEquals(
            listOf("Dr. João Silva", "Dra. Maria Souza", "Dr. Pedro Alves"),
            state.nomesAbas,
        )
        assertEquals("Dra. Maria Souza", state.profissionalAtual)
    }

    @Test
    fun `profissionalAtual retorna vazio quando indice esta fora dos limites`() {
        val state = FilaUiState(
            abas = linkedMapOf("1" to "Dr. João Silva"),
            selectedTabIndex = 5,
        )

        assertEquals("", state.profissionalAtual)
        assertEquals("", state.copy(selectedTabIndex = -1).profissionalAtual)
    }

    @Test
    fun `contrato FilaRepository retorna profissionais e fila por chave`() = runBlocking {
        val filaDrJoao = listOf(
            PacienteFila(nome = "Ana", isUsuario = false),
            PacienteFila(nome = "Carlos", isUsuario = true),
        )
        val repository: FilaRepository = FakeFilaRepository(
            profissionais = linkedMapOf(
                "prof-1" to "Dr. João Silva",
                "prof-2" to "Dra. Maria Souza",
            ),
            filasPorChave = mapOf("prof-1" to filaDrJoao),
        )

        val profissionais = repository.obterProfissionais()
        val fila = repository.obterFila("prof-1")
        val filaVazia = repository.obterFila("inexistente")

        assertEquals(mapOf("prof-1" to "Dr. João Silva", "prof-2" to "Dra. Maria Souza"), profissionais)
        assertEquals(filaDrJoao, fila)
        assertTrue(filaVazia.isEmpty())
    }
}
