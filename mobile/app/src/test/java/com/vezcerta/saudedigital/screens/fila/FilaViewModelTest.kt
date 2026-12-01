package com.vezcerta.saudedigital.screens.fila

import com.vezcerta.saudedigital.network.ApiResult
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FilaViewModelTest {

    private class FakeFilaRepository(
        private val profissionaisResult: ApiResult<List<ProfissionalFilaDto>> = ApiResult.Sucesso(emptyList()),
        private val filasPorProfissional: Map<Int, FilaResponseDto> = emptyMap(),
        private val estimativasPorProfissional: Map<Int, EstimativaResponseDto> = emptyMap(),
        private val cancelamentoResult: ApiResult<CancelamentoResponseDto> = ApiResult.Sucesso(
            CancelamentoResponseDto(id = 1, status = "PENDENTE", dataHoraSolicitacao = "2026-12-01T10:00:00Z")
        ),
    ) : FilaRepository {

        override suspend fun obterProfissionais(): ApiResult<List<ProfissionalFilaDto>> =
            profissionaisResult

        override suspend fun obterFila(profissionalId: Int?): ApiResult<FilaResponseDto> {
            val id = profissionalId ?: return ApiResult.Sucesso(FilaResponseDto())
            val fila = filasPorProfissional[id] ?: return ApiResult.Sucesso(FilaResponseDto())
            return ApiResult.Sucesso(fila)
        }

        override suspend fun obterEstimativa(profissionalId: Int?): ApiResult<EstimativaResponseDto> {
            val id = profissionalId ?: return ApiResult.Sucesso(EstimativaResponseDto())
            val estimativa = estimativasPorProfissional[id] ?: return ApiResult.Sucesso(EstimativaResponseDto())
            return ApiResult.Sucesso(estimativa)
        }

        override suspend fun solicitarCancelamento(profissionalId: Int?): ApiResult<CancelamentoResponseDto> =
            cancelamentoResult
    }

    @Test
    fun `estado inicial possui valores padrao vazios`() {
        val state = FilaUiState()

        assertTrue(state.profissionais.isEmpty())
        assertEquals(0, state.selectedTabIndex)
        assertTrue(state.fila.isEmpty())
        assertNull(state.minhaPosicao)
        assertNull(state.aFrente)
        assertNull(state.estimativaMinutos)
        assertFalse(state.carregando)
        assertNull(state.erro)
        assertEquals(CancelamentoDialogState.Oculto, state.cancelamentoDialog)
        assertTrue(state.nomesAbas.isEmpty())
        assertNull(state.profissionalSelecionado)
        assertEquals("", state.profissionalAtual)
    }

    @Test
    fun `nomesAbas profissionalSelecionado e profissionalAtual refletem lista e indice selecionado`() {
        val drJoao = ProfissionalFilaDto(id = 1, nome = "Dr. João Silva", cargo = "Clínico Geral")
        val draMaria = ProfissionalFilaDto(id = 2, nome = "Dra. Maria Souza", cargo = "Enfermeira")
        val drPedro = ProfissionalFilaDto(id = 3, nome = "Dr. Pedro Alves", cargo = "Dentista")

        val state = FilaUiState(
            profissionais = listOf(drJoao, draMaria, drPedro),
            selectedTabIndex = 1,
        )

        assertEquals(
            listOf("Dr. João Silva", "Dra. Maria Souza", "Dr. Pedro Alves"),
            state.nomesAbas,
        )
        assertEquals(draMaria, state.profissionalSelecionado)
        assertEquals("Dra. Maria Souza", state.profissionalAtual)
    }

    @Test
    fun `profissionalSelecionado e profissionalAtual tratam indice fora dos limites`() {
        val state = FilaUiState(
            profissionais = listOf(ProfissionalFilaDto(id = 1, nome = "Dr. João Silva")),
            selectedTabIndex = 5,
        )

        assertNull(state.profissionalSelecionado)
        assertEquals("", state.profissionalAtual)

        val stateNegativo = state.copy(selectedTabIndex = -1)
        assertNull(stateNegativo.profissionalSelecionado)
        assertEquals("", stateNegativo.profissionalAtual)
    }

    @Test
    fun `PacienteFila isUsuario reflete campo voce`() {
        val outroPaciente = PacienteFila(posicao = 1, nome = "Ana", voce = false)
        val pacienteLogado = PacienteFila(posicao = 2, nome = "Carlos", voce = true)

        assertFalse(outroPaciente.isUsuario)
        assertTrue(pacienteLogado.isUsuario)
    }

    @Test
    fun `contrato FilaRepository retorna profissionais fila estimativa e cancelamento`() = runBlocking {
        val prof1 = ProfissionalFilaDto(id = 1, nome = "Dr. João Silva", cargo = "Clínico Geral")
        val prof2 = ProfissionalFilaDto(id = 2, nome = "Dra. Maria Souza", cargo = "Enfermeira")
        val filaDrJoao = listOf(
            PacienteFila(posicao = 1, nome = "Ana", voce = false),
            PacienteFila(posicao = 2, nome = "Carlos", voce = true),
        )
        val repository: FilaRepository = FakeFilaRepository(
            profissionaisResult = ApiResult.Sucesso(listOf(prof1, prof2)),
            filasPorProfissional = mapOf(
                1 to FilaResponseDto(
                    profissional = prof1,
                    minhaPosicao = 2,
                    fila = filaDrJoao,
                ),
            ),
            estimativasPorProfissional = mapOf(
                1 to EstimativaResponseDto(
                    profissional = prof1,
                    minhaPosicao = 2,
                    aFrente = 1,
                    estimativaMinutos = 15,
                ),
            ),
        )

        val profissionais = repository.obterProfissionais()
        val fila = repository.obterFila(1)
        val filaVazia = repository.obterFila(999)
        val estimativa = repository.obterEstimativa(1)
        val cancelamento = repository.solicitarCancelamento(1)

        assertEquals(ApiResult.Sucesso(listOf(prof1, prof2)), profissionais)
        assertEquals(
            ApiResult.Sucesso(
                FilaResponseDto(profissional = prof1, minhaPosicao = 2, fila = filaDrJoao)
            ),
            fila,
        )
        assertEquals(ApiResult.Sucesso(FilaResponseDto()), filaVazia)
        assertEquals(
            ApiResult.Sucesso(
                EstimativaResponseDto(
                    profissional = prof1,
                    minhaPosicao = 2,
                    aFrente = 1,
                    estimativaMinutos = 15,
                )
            ),
            estimativa,
        )
        assertEquals(
            ApiResult.Sucesso(
                CancelamentoResponseDto(
                    id = 1,
                    status = "PENDENTE",
                    dataHoraSolicitacao = "2026-12-01T10:00:00Z",
                )
            ),
            cancelamento,
        )
    }

    @Test
    fun `contrato FilaRepository propaga erro de API`() = runBlocking {
        val erroEsperado = ApiResult.Erro(
            mensagem = "Você não está em nenhuma fila",
            statusCode = 404,
        )
        val repository: FilaRepository = FakeFilaRepository(
            profissionaisResult = ApiResult.Erro("Sessão expirada. Faça login novamente.", statusCode = 401),
            cancelamentoResult = erroEsperado,
        )

        val profissionais = repository.obterProfissionais()
        val cancelamento = repository.solicitarCancelamento(1)

        assertTrue(profissionais is ApiResult.Erro)
        assertEquals(401, (profissionais as ApiResult.Erro).statusCode)
        assertEquals(erroEsperado, cancelamento)
    }
}
