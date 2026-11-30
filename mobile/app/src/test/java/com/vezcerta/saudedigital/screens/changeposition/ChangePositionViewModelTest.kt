package com.vezcerta.saudedigital.screens.changeposition

import org.junit.Assert.assertEquals
import org.junit.Test

class ChangePositionViewModelTest {

    @Test
    fun `estado inicial padrao possui valores vazios e zerados`() {
        val viewModel = ChangePositionViewModel()

        assertEquals(ChangePositionUiState(), viewModel.uiState.value)
        assertEquals(0, viewModel.uiState.value.posicaoAnterior)
        assertEquals(0, viewModel.uiState.value.novaPosicao)
        assertEquals("", viewModel.uiState.value.especialidade)
        assertEquals("", viewModel.uiState.value.medico)
        assertEquals("", viewModel.uiState.value.horarioAtualizacao)
    }

    @Test
    fun `estado inicial customizado e preservado`() {
        val estadoInicial = ChangePositionUiState(
            posicaoAnterior = 5,
            novaPosicao = 8,
            especialidade = "Consulta de Clínica Geral",
            medico = "Dra. Marina Costa",
            horarioAtualizacao = "14:32",
        )
        val viewModel = ChangePositionViewModel(estadoInicial = estadoInicial)

        assertEquals(estadoInicial, viewModel.uiState.value)
    }

    @Test
    fun `atualizarPosicao atualiza todos os campos do uiState`() {
        val viewModel = ChangePositionViewModel(
            estadoInicial = ChangePositionUiState(
                posicaoAnterior = 5,
                novaPosicao = 8,
                especialidade = "Consulta de Clínica Geral",
                medico = "Dra. Marina Costa",
                horarioAtualizacao = "14:32",
            ),
        )

        viewModel.atualizarPosicao(
            posicaoAnterior = 8,
            novaPosicao = 4,
            especialidade = "Cardiologia",
            medico = "Dr. Carlos Mendes",
            horarioAtualizacao = "15:10",
        )

        assertEquals(
            ChangePositionUiState(
                posicaoAnterior = 8,
                novaPosicao = 4,
                especialidade = "Cardiologia",
                medico = "Dr. Carlos Mendes",
                horarioAtualizacao = "15:10",
            ),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `factory cria ViewModel com estado inicial fornecido`() {
        val estadoInicial = ChangePositionUiState(
            posicaoAnterior = 3,
            novaPosicao = 2,
            especialidade = "Pediatria",
            medico = "Dra. Ana Paula",
            horarioAtualizacao = "09:45",
        )
        val factory = ChangePositionViewModel.factory(estadoInicial)

        val viewModel = factory.create(ChangePositionViewModel::class.java)

        assertEquals(estadoInicial, viewModel.uiState.value)
    }
}
