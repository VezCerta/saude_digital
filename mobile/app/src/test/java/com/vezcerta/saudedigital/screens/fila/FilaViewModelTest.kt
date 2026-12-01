package com.vezcerta.saudedigital.screens.fila

import com.vezcerta.saudedigital.network.ApiResult
import com.vezcerta.saudedigital.testutil.MainDispatcherRule
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FilaViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private class FakeFilaRepository(
        var profissionaisResult: ApiResult<List<ProfissionalFilaDto>> = ApiResult.Sucesso(emptyList()),
        var filasPorProfissional: Map<Int, FilaResponseDto> = emptyMap(),
        var estimativasPorProfissional: Map<Int, EstimativaResponseDto> = emptyMap(),
        var cancelamentoResult: ApiResult<CancelamentoResponseDto> = ApiResult.Sucesso(
            CancelamentoResponseDto(id = 1, status = "PENDENTE", dataHoraSolicitacao = "2026-12-01T10:00:00Z")
        ),
        var filaResultOverride: ((Int?) -> ApiResult<FilaResponseDto>)? = null,
        var estimativaResultOverride: ((Int?) -> ApiResult<EstimativaResponseDto>)? = null,
        var onObterFila: (suspend (Int?) -> Unit)? = null,
        var onObterEstimativa: (suspend (Int?) -> Unit)? = null,
        var onSolicitarCancelamento: (suspend (Int?) -> ApiResult<CancelamentoResponseDto>)? = null,
    ) : FilaRepository {

        var obterProfissionaisCalls: Int = 0
            private set
        val obterFilaIds = mutableListOf<Int?>()
        val obterEstimativaIds = mutableListOf<Int?>()
        val solicitarCancelamentoIds = mutableListOf<Int?>()

        fun limparHistoricoChamadas() {
            obterProfissionaisCalls = 0
            obterFilaIds.clear()
            obterEstimativaIds.clear()
            solicitarCancelamentoIds.clear()
        }

        override suspend fun obterProfissionais(): ApiResult<List<ProfissionalFilaDto>> {
            obterProfissionaisCalls++
            return profissionaisResult
        }

        override suspend fun obterFila(profissionalId: Int?): ApiResult<FilaResponseDto> {
            obterFilaIds.add(profissionalId)
            onObterFila?.invoke(profissionalId)
            filaResultOverride?.let { return it(profissionalId) }
            val id = profissionalId ?: return ApiResult.Sucesso(FilaResponseDto())
            val fila = filasPorProfissional[id] ?: return ApiResult.Sucesso(FilaResponseDto())
            return ApiResult.Sucesso(fila)
        }

        override suspend fun obterEstimativa(profissionalId: Int?): ApiResult<EstimativaResponseDto> {
            obterEstimativaIds.add(profissionalId)
            onObterEstimativa?.invoke(profissionalId)
            estimativaResultOverride?.let { return it(profissionalId) }
            val id = profissionalId ?: return ApiResult.Sucesso(EstimativaResponseDto())
            val estimativa = estimativasPorProfissional[id] ?: return ApiResult.Sucesso(EstimativaResponseDto())
            return ApiResult.Sucesso(estimativa)
        }

        override suspend fun solicitarCancelamento(profissionalId: Int?): ApiResult<CancelamentoResponseDto> {
            solicitarCancelamentoIds.add(profissionalId)
            onSolicitarCancelamento?.let { return it(profissionalId) }
            return cancelamentoResult
        }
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

    @Test
    fun `init carrega profissionais e busca fila e estimativa em paralelo`() = runTest(mainDispatcherRule.testDispatcher) {
        val prof1 = ProfissionalFilaDto(id = 1, nome = "Dr. João Silva", cargo = "Clínico Geral")
        val prof2 = ProfissionalFilaDto(id = 2, nome = "Dra. Maria Souza", cargo = "Enfermeira")
        val filaProf1 = listOf(
            PacienteFila(posicao = 1, nome = "Ana", voce = false),
            PacienteFila(posicao = 2, nome = "Carlos", voce = true),
        )
        val repo = FakeFilaRepository(
            profissionaisResult = ApiResult.Sucesso(listOf(prof1, prof2)),
            filasPorProfissional = mapOf(
                1 to FilaResponseDto(profissional = prof1, minhaPosicao = 2, fila = filaProf1),
            ),
            estimativasPorProfissional = mapOf(
                1 to EstimativaResponseDto(
                    profissional = prof1,
                    minhaPosicao = 2,
                    aFrente = 1,
                    estimativaMinutos = 15,
                ),
            ),
            onObterFila = { delay(100) },
            onObterEstimativa = { delay(100) },
        )

        val viewModel = FilaViewModel(repo)
        advanceUntilIdle()

        assertEquals(100L, currentTime)
        val state = viewModel.uiState.value
        assertEquals(listOf(prof1, prof2), state.profissionais)
        assertEquals(0, state.selectedTabIndex)
        assertEquals(filaProf1, state.fila)
        assertEquals(2, state.minhaPosicao)
        assertEquals(1, state.aFrente)
        assertEquals(15, state.estimativaMinutos)
        assertFalse(state.carregando)
        assertNull(state.erro)
        assertEquals(listOf<Int?>(1), repo.obterFilaIds)
        assertEquals(listOf<Int?>(1), repo.obterEstimativaIds)
    }

    @Test
    fun `carregarAbas com lista de profissionais vazia limpa estado sem chamar fila ou estimativa`() = runTest(mainDispatcherRule.testDispatcher) {
        val prof1 = ProfissionalFilaDto(id = 1, nome = "Dr. João Silva", cargo = "Clínico Geral")
        val repo = FakeFilaRepository(
            profissionaisResult = ApiResult.Sucesso(listOf(prof1)),
            filasPorProfissional = mapOf(
                1 to FilaResponseDto(
                    profissional = prof1,
                    minhaPosicao = 2,
                    fila = listOf(PacienteFila(posicao = 2, nome = "Carlos", voce = true)),
                ),
            ),
            estimativasPorProfissional = mapOf(
                1 to EstimativaResponseDto(profissional = prof1, minhaPosicao = 2, aFrente = 1, estimativaMinutos = 20),
            ),
        )

        val viewModel = FilaViewModel(repo)
        advanceUntilIdle()
        assertEquals(listOf(prof1), viewModel.uiState.value.profissionais)

        repo.profissionaisResult = ApiResult.Sucesso(emptyList())
        repo.limparHistoricoChamadas()

        viewModel.carregarAbas()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.profissionais.isEmpty())
        assertEquals(0, state.selectedTabIndex)
        assertTrue(state.fila.isEmpty())
        assertNull(state.minhaPosicao)
        assertNull(state.aFrente)
        assertNull(state.estimativaMinutos)
        assertFalse(state.carregando)
        assertNull(state.erro)
        assertTrue(repo.obterFilaIds.isEmpty())
        assertTrue(repo.obterEstimativaIds.isEmpty())
    }

    @Test
    fun `init define erro e carregando false quando obterProfissionais falha`() = runTest(mainDispatcherRule.testDispatcher) {
        val repo = FakeFilaRepository(
            profissionaisResult = ApiResult.Erro("Falha ao buscar profissionais", statusCode = 500),
        )

        val viewModel = FilaViewModel(repo)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.profissionais.isEmpty())
        assertEquals(0, state.selectedTabIndex)
        assertTrue(state.fila.isEmpty())
        assertNull(state.minhaPosicao)
        assertNull(state.aFrente)
        assertNull(state.estimativaMinutos)
        assertFalse(state.carregando)
        assertEquals("Falha ao buscar profissionais", state.erro)
        assertTrue(repo.obterFilaIds.isEmpty())
        assertTrue(repo.obterEstimativaIds.isEmpty())
    }

    @Test
    fun `usa fallback de aFrente quando obterEstimativa retorna erro`() = runTest(mainDispatcherRule.testDispatcher) {
        val prof1 = ProfissionalFilaDto(id = 1, nome = "Dr. João Silva", cargo = "Clínico Geral")
        val repo = FakeFilaRepository(
            profissionaisResult = ApiResult.Sucesso(listOf(prof1)),
            filasPorProfissional = mapOf(
                1 to FilaResponseDto(
                    profissional = prof1,
                    minhaPosicao = 4,
                    fila = listOf(PacienteFila(posicao = 4, nome = "Carlos", voce = true)),
                ),
            ),
            estimativaResultOverride = { ApiResult.Erro("Estimativa indisponível") },
        )

        val viewModel = FilaViewModel(repo)
        advanceUntilIdle()

        assertEquals(4, viewModel.uiState.value.minhaPosicao)
        assertEquals(3, viewModel.uiState.value.aFrente)
        assertNull(viewModel.uiState.value.estimativaMinutos)
        assertNull(viewModel.uiState.value.erro)

        repo.filasPorProfissional = mapOf(
            1 to FilaResponseDto(
                profissional = prof1,
                minhaPosicao = 1,
                fila = listOf(PacienteFila(posicao = 1, nome = "Carlos", voce = true)),
            ),
        )
        viewModel.carregarAbas()
        advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.minhaPosicao)
        assertEquals(0, viewModel.uiState.value.aFrente)
    }

    @Test
    fun `usa minhaPosicao da estimativa quando filaDados minhaPosicao e nulo`() = runTest(mainDispatcherRule.testDispatcher) {
        val prof1 = ProfissionalFilaDto(id = 1, nome = "Dr. João Silva", cargo = "Clínico Geral")
        val repo = FakeFilaRepository(
            profissionaisResult = ApiResult.Sucesso(listOf(prof1)),
            filasPorProfissional = mapOf(
                1 to FilaResponseDto(
                    profissional = prof1,
                    minhaPosicao = null,
                    fila = listOf(PacienteFila(posicao = 5, nome = "Carlos", voce = true)),
                ),
            ),
            estimativasPorProfissional = mapOf(
                1 to EstimativaResponseDto(
                    profissional = prof1,
                    minhaPosicao = 5,
                    aFrente = 4,
                    estimativaMinutos = 30,
                ),
            ),
        )

        val viewModel = FilaViewModel(repo)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(5, state.minhaPosicao)
        assertEquals(4, state.aFrente)
        assertEquals(30, state.estimativaMinutos)
    }

    @Test
    fun `mudarFila ignora indice invalido e atualiza aba quando indice e valido`() = runTest(mainDispatcherRule.testDispatcher) {
        val prof1 = ProfissionalFilaDto(id = 1, nome = "Dr. João Silva", cargo = "Clínico Geral")
        val prof2 = ProfissionalFilaDto(id = 2, nome = "Dra. Maria Souza", cargo = "Enfermeira")
        val filaProf2 = listOf(PacienteFila(posicao = 3, nome = "Carlos", voce = true))
        val repo = FakeFilaRepository(
            profissionaisResult = ApiResult.Sucesso(listOf(prof1, prof2)),
            filasPorProfissional = mapOf(
                1 to FilaResponseDto(profissional = prof1, minhaPosicao = 1),
                2 to FilaResponseDto(profissional = prof2, minhaPosicao = 3, fila = filaProf2),
            ),
            estimativasPorProfissional = mapOf(
                1 to EstimativaResponseDto(profissional = prof1, minhaPosicao = 1, aFrente = 0, estimativaMinutos = 5),
                2 to EstimativaResponseDto(profissional = prof2, minhaPosicao = 3, aFrente = 2, estimativaMinutos = 25),
            ),
        )

        val viewModel = FilaViewModel(repo)
        advanceUntilIdle()
        repo.limparHistoricoChamadas()

        viewModel.mudarFila(-1)
        viewModel.mudarFila(2)
        advanceUntilIdle()

        assertEquals(0, viewModel.uiState.value.selectedTabIndex)
        assertTrue(repo.obterFilaIds.isEmpty())
        assertTrue(repo.obterEstimativaIds.isEmpty())

        viewModel.mudarFila(1)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(1, state.selectedTabIndex)
        assertEquals(prof2, state.profissionalSelecionado)
        assertEquals(filaProf2, state.fila)
        assertEquals(3, state.minhaPosicao)
        assertEquals(2, state.aFrente)
        assertEquals(25, state.estimativaMinutos)
        assertFalse(state.carregando)
        assertNull(state.erro)
        assertEquals(listOf<Int?>(2), repo.obterFilaIds)
        assertEquals(listOf<Int?>(2), repo.obterEstimativaIds)
    }

    @Test
    fun `atualizarSilenciosamente atualiza sem carregando true e emite PosicaoAlterada quando posicao muda`() = runTest(mainDispatcherRule.testDispatcher) {
        val prof1 = ProfissionalFilaDto(id = 1, nome = "Dr. João Silva", cargo = "Clínico Geral")
        val repo = FakeFilaRepository(
            profissionaisResult = ApiResult.Sucesso(listOf(prof1)),
            filasPorProfissional = mapOf(
                1 to FilaResponseDto(profissional = prof1, minhaPosicao = 3),
            ),
            estimativasPorProfissional = mapOf(
                1 to EstimativaResponseDto(profissional = prof1, minhaPosicao = 3, aFrente = 2, estimativaMinutos = 20),
            ),
        )

        val viewModel = FilaViewModel(repo)
        advanceUntilIdle()

        val estadosObservados = mutableListOf<FilaUiState>()
        val eventosObservados = mutableListOf<FilaEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect { estadosObservados.add(it) }
        }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.events.collect { eventosObservados.add(it) }
        }
        estadosObservados.clear()

        repo.filasPorProfissional = mapOf(
            1 to FilaResponseDto(
                profissional = prof1,
                minhaPosicao = 2,
                fila = listOf(PacienteFila(posicao = 2, nome = "Carlos", voce = true)),
            ),
        )
        repo.estimativasPorProfissional = mapOf(
            1 to EstimativaResponseDto(profissional = prof1, minhaPosicao = 2, aFrente = 1, estimativaMinutos = 10),
        )

        viewModel.atualizarSilenciosamente()
        advanceUntilIdle()

        assertTrue(estadosObservados.none { it.carregando })
        assertEquals(2, viewModel.uiState.value.minhaPosicao)
        assertEquals(1, viewModel.uiState.value.aFrente)
        assertEquals(10, viewModel.uiState.value.estimativaMinutos)
        assertEquals(1, eventosObservados.size)
        val evento = eventosObservados.single() as FilaEvent.PosicaoAlterada
        assertEquals(3, evento.posicaoAnterior)
        assertEquals(2, evento.novaPosicao)
        assertEquals("Clínico Geral", evento.especialidade)
        assertEquals("Dr. João Silva", evento.medico)
        assertTrue(Regex("^\\d{2}:\\d{2}$").matches(evento.horarioAtualizacao))
    }

    @Test
    fun `atualizarSilenciosamente usa Atendimento quando cargo for nulo ou em branco`() = runTest(mainDispatcherRule.testDispatcher) {
        val profCargoNulo = ProfissionalFilaDto(id = 1, nome = "Dr. A", cargo = null)
        val profCargoEmBranco = ProfissionalFilaDto(id = 2, nome = "Dra. B", cargo = "   ")
        val repo = FakeFilaRepository(
            profissionaisResult = ApiResult.Sucesso(listOf(profCargoNulo, profCargoEmBranco)),
            filasPorProfissional = mapOf(
                1 to FilaResponseDto(profissional = profCargoNulo, minhaPosicao = 4),
                2 to FilaResponseDto(profissional = profCargoEmBranco, minhaPosicao = 5),
            ),
        )

        val viewModel = FilaViewModel(repo)
        advanceUntilIdle()

        val eventosObservados = mutableListOf<FilaEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.events.collect { eventosObservados.add(it) }
        }

        repo.filasPorProfissional = mapOf(
            1 to FilaResponseDto(profissional = profCargoNulo, minhaPosicao = 3),
            2 to FilaResponseDto(profissional = profCargoEmBranco, minhaPosicao = 5),
        )
        viewModel.atualizarSilenciosamente()
        advanceUntilIdle()

        viewModel.mudarFila(1)
        advanceUntilIdle()
        repo.filasPorProfissional = mapOf(
            1 to FilaResponseDto(profissional = profCargoNulo, minhaPosicao = 3),
            2 to FilaResponseDto(profissional = profCargoEmBranco, minhaPosicao = 2),
        )
        viewModel.atualizarSilenciosamente()
        advanceUntilIdle()

        assertEquals(2, eventosObservados.size)
        val evento1 = eventosObservados[0] as FilaEvent.PosicaoAlterada
        val evento2 = eventosObservados[1] as FilaEvent.PosicaoAlterada
        assertEquals("Atendimento", evento1.especialidade)
        assertEquals("Dr. A", evento1.medico)
        assertEquals("Atendimento", evento2.especialidade)
        assertEquals("Dra. B", evento2.medico)
    }

    @Test
    fun `atualizarSilenciosamente nao emite evento quando posicao nao muda`() = runTest(mainDispatcherRule.testDispatcher) {
        val prof1 = ProfissionalFilaDto(id = 1, nome = "Dr. João Silva", cargo = "Clínico Geral")
        val repo = FakeFilaRepository(
            profissionaisResult = ApiResult.Sucesso(listOf(prof1)),
            filasPorProfissional = mapOf(
                1 to FilaResponseDto(profissional = prof1, minhaPosicao = 3),
            ),
        )

        val viewModel = FilaViewModel(repo)
        advanceUntilIdle()

        val eventosObservados = mutableListOf<FilaEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.events.collect { eventosObservados.add(it) }
        }

        viewModel.atualizarSilenciosamente()
        advanceUntilIdle()

        assertTrue(eventosObservados.isEmpty())
    }

    @Test
    fun `atualizarSilenciosamente nao apaga estado nem define erro quando polling falha`() = runTest(mainDispatcherRule.testDispatcher) {
        val prof1 = ProfissionalFilaDto(id = 1, nome = "Dr. João Silva", cargo = "Clínico Geral")
        val filaInicial = listOf(PacienteFila(posicao = 3, nome = "Carlos", voce = true))
        val repo = FakeFilaRepository(
            profissionaisResult = ApiResult.Sucesso(listOf(prof1)),
            filasPorProfissional = mapOf(
                1 to FilaResponseDto(profissional = prof1, minhaPosicao = 3, fila = filaInicial),
            ),
            estimativasPorProfissional = mapOf(
                1 to EstimativaResponseDto(profissional = prof1, minhaPosicao = 3, aFrente = 2, estimativaMinutos = 20),
            ),
        )

        val viewModel = FilaViewModel(repo)
        advanceUntilIdle()

        repo.filaResultOverride = { ApiResult.Erro("Falha temporária de rede") }
        viewModel.atualizarSilenciosamente()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(filaInicial, state.fila)
        assertEquals(3, state.minhaPosicao)
        assertEquals(2, state.aFrente)
        assertEquals(20, state.estimativaMinutos)
        assertNull(state.erro)
        assertFalse(state.carregando)
    }

    @Test
    fun `fluxo de cancelamento passa por Confirmacao Processando Confirmado ignorando duplo clique e Oculto`() = runTest(mainDispatcherRule.testDispatcher) {
        val prof1 = ProfissionalFilaDto(id = 7, nome = "Dr. Carlos Mendes", cargo = "Cardiologia")
        val cancelamentoDeferred = CompletableDeferred<ApiResult<CancelamentoResponseDto>>()
        val repo = FakeFilaRepository(
            profissionaisResult = ApiResult.Sucesso(listOf(prof1)),
            onSolicitarCancelamento = { cancelamentoDeferred.await() },
        )

        val viewModel = FilaViewModel(repo)
        advanceUntilIdle()

        assertEquals(CancelamentoDialogState.Oculto, viewModel.uiState.value.cancelamentoDialog)

        viewModel.abrirDialogCancelamento()
        assertEquals(CancelamentoDialogState.Confirmacao, viewModel.uiState.value.cancelamentoDialog)

        viewModel.confirmarCancelamento()
        runCurrent()
        assertEquals(CancelamentoDialogState.Processando, viewModel.uiState.value.cancelamentoDialog)
        assertEquals(listOf<Int?>(7), repo.solicitarCancelamentoIds)

        viewModel.confirmarCancelamento()
        runCurrent()
        assertEquals(1, repo.solicitarCancelamentoIds.size)
        assertEquals(CancelamentoDialogState.Processando, viewModel.uiState.value.cancelamentoDialog)

        cancelamentoDeferred.complete(
            ApiResult.Sucesso(
                CancelamentoResponseDto(id = 10, status = "PENDENTE", dataHoraSolicitacao = "2026-12-01T10:00:00Z")
            )
        )
        advanceUntilIdle()
        assertEquals(CancelamentoDialogState.Confirmado, viewModel.uiState.value.cancelamentoDialog)

        viewModel.fecharDialogCancelamento()
        assertEquals(CancelamentoDialogState.Oculto, viewModel.uiState.value.cancelamentoDialog)
    }

    @Test
    fun `confirmarCancelamento define Erro quando solicitacao falha e fecharDialogCancelamento oculta`() = runTest(mainDispatcherRule.testDispatcher) {
        val prof1 = ProfissionalFilaDto(id = 7, nome = "Dr. Carlos Mendes", cargo = "Cardiologia")
        val repo = FakeFilaRepository(
            profissionaisResult = ApiResult.Sucesso(listOf(prof1)),
            cancelamentoResult = ApiResult.Erro("Você não está na fila", statusCode = 404),
        )

        val viewModel = FilaViewModel(repo)
        advanceUntilIdle()

        viewModel.abrirDialogCancelamento()
        viewModel.confirmarCancelamento()
        advanceUntilIdle()

        assertEquals(
            CancelamentoDialogState.Erro("Você não está na fila"),
            viewModel.uiState.value.cancelamentoDialog,
        )

        viewModel.fecharDialogCancelamento()
        assertEquals(CancelamentoDialogState.Oculto, viewModel.uiState.value.cancelamentoDialog)
    }

    @Test
    fun `factory cria FilaViewModel com o repositorio fornecido`() = runTest(mainDispatcherRule.testDispatcher) {
        val prof1 = ProfissionalFilaDto(id = 5, nome = "Dra. Helena", cargo = "Pediatria")
        val repo = FakeFilaRepository(
            profissionaisResult = ApiResult.Sucesso(listOf(prof1)),
            filasPorProfissional = mapOf(
                5 to FilaResponseDto(profissional = prof1, minhaPosicao = 1),
            ),
        )

        val factory = FilaViewModel.factory(repo)
        val viewModel = factory.create(FilaViewModel::class.java)
        advanceUntilIdle()

        assertEquals(listOf(prof1), viewModel.uiState.value.profissionais)
        assertEquals(1, viewModel.uiState.value.minhaPosicao)
    }
}
