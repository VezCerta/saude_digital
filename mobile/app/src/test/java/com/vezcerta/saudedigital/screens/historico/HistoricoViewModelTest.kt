package com.vezcerta.saudedigital.screens.historico

import com.vezcerta.saudedigital.network.ApiResult
import com.vezcerta.saudedigital.network.PacienteSessao
import com.vezcerta.saudedigital.network.SessionManager
import com.vezcerta.saudedigital.testutil.MainDispatcherRule
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HistoricoViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private class FakeHistoricoRepository(
        var resultado: ApiResult<List<ConsultaHistoricoItem>> = ApiResult.Sucesso(emptyList()),
    ) : HistoricoRepository {
        var gate: CompletableDeferred<Unit>? = null

        override suspend fun obterHistorico(): ApiResult<List<ConsultaHistoricoItem>> {
            gate?.await()
            return resultado
        }
    }

    @Before
    fun setUp() {
        SessionManager.limparSessao()
    }

    @After
    fun tearDown() {
        SessionManager.limparSessao()
    }

    @Test
    fun `formatarDataConsulta converte timestamp ISO completo para dd_MM_yyyy`() {
        assertEquals("24/09/2026", formatarDataConsulta("2026-09-24T13:00:00.000Z"))
        assertEquals("06/08/2026", formatarDataConsulta("2026-08-06T08:30:00-03:00"))
    }

    @Test
    fun `formatarDataConsulta converte data simples YYYY-MM-DD para dd_MM_yyyy`() {
        assertEquals("24/09/2026", formatarDataConsulta("2026-09-24"))
        assertEquals("01/01/2025", formatarDataConsulta("  2025-01-01  "))
    }

    @Test
    fun `formatarDataConsulta retorna fallback para entrada nula ou invalida`() {
        assertEquals("Data não informada", formatarDataConsulta(null))
        assertEquals("Data não informada", formatarDataConsulta(""))
        assertEquals("Data não informada", formatarDataConsulta("   "))
        assertEquals("Data não informada", formatarDataConsulta("data-invalida"))
        assertEquals("Data não informada", formatarDataConsulta("2026-13-01"))
        assertEquals("Data não informada", formatarDataConsulta("2026-09-00"))
    }

    @Test
    fun `toItem mapeia todos os campos da consulta corretamente`() {
        val dto = ConsultaHistoricoDto(
            id = 15,
            profissional = ProfissionalHistoricoDto(
                id = 3,
                nome = "Dra. Cristiane Cardoso",
                cargo = "Médica",
            ),
            data = "2026-09-24T13:00:00.000Z",
            situacao = "Atendido",
        )

        val item = dto.toItem()

        assertEquals(15, item.id)
        assertEquals("Dra. Cristiane Cardoso", item.profissionalNome)
        assertEquals("24/09/2026", item.dataFormatada)
        assertEquals("Atendido", item.situacao)
    }

    @Test
    fun `toItem preenche fallbacks seguros quando profissional ou data sao nulos`() {
        val dto = ConsultaHistoricoDto(
            id = 9,
            profissional = null,
            data = null,
            situacao = "  ",
        )

        val item = dto.toItem()

        assertEquals(9, item.id)
        assertEquals("Profissional não informado", item.profissionalNome)
        assertEquals("Data não informada", item.dataFormatada)
        assertEquals("Não informada", item.situacao)
    }

    @Test
    fun `obterHistorico retorna lista mapeada em fake repository com sucesso`() = runBlocking {
        val dtos = listOf(
            ConsultaHistoricoDto(
                id = 1,
                profissional = ProfissionalHistoricoDto(id = 10, nome = "Dr. Márcio Gomes"),
                data = "2026-09-10T10:00:00.000Z",
                situacao = "Desistiu",
            ),
            ConsultaHistoricoDto(
                id = 2,
                profissional = ProfissionalHistoricoDto(id = 11, nome = "Dra. Cristiane Cardoso"),
                data = "2026-08-21",
                situacao = "Atendido",
            ),
        )
        val fakeRepository = object : HistoricoRepository {
            override suspend fun obterHistorico(): ApiResult<List<ConsultaHistoricoItem>> =
                ApiResult.Sucesso(dtos.map { it.toItem() })
        }

        val resultado = fakeRepository.obterHistorico()

        assertTrue(resultado is ApiResult.Sucesso)
        val dados = (resultado as ApiResult.Sucesso).dados
        assertEquals(2, dados.size)
        assertEquals("Dr. Márcio Gomes", dados[0].profissionalNome)
        assertEquals("10/09/2026", dados[0].dataFormatada)
        assertEquals("Desistiu", dados[0].situacao)
        assertEquals("Dra. Cristiane Cardoso", dados[1].profissionalNome)
        assertEquals("21/08/2026", dados[1].dataFormatada)
        assertEquals("Atendido", dados[1].situacao)
    }

    @Test
    fun `obterHistorico retorna erro em fake repository quando falha`() = runBlocking {
        val fakeRepository = object : HistoricoRepository {
            override suspend fun obterHistorico(): ApiResult<List<ConsultaHistoricoItem>> =
                ApiResult.Erro(mensagem = "Sessão expirada. Faça login novamente.", statusCode = 401)
        }

        val resultado = fakeRepository.obterHistorico()

        assertTrue(resultado is ApiResult.Erro)
        val erro = resultado as ApiResult.Erro
        assertEquals(401, erro.statusCode)
        assertEquals("Sessão expirada. Faça login novamente.", erro.mensagem)
    }

    @Test
    fun `init transita de Loading para Success usando nome do SessionManager`() =
        runTest(mainDispatcherRule.testDispatcher) {
            SessionManager.salvarSessao(
                token = "token-valido",
                paciente = PacienteSessao(id = 1, nome = "  Maria Oliveira  "),
            )
            val consultas = listOf(
                ConsultaHistoricoItem(
                    id = 1,
                    profissionalNome = "Dr. Márcio Gomes",
                    dataFormatada = "10/09/2026",
                    situacao = "Atendido",
                ),
            )
            val repository = FakeHistoricoRepository(ApiResult.Sucesso(consultas))

            val viewModel = HistoricoViewModel(repository)

            assertEquals(HistoricoUiState.Loading, viewModel.uiState.value)

            advanceUntilIdle()

            assertEquals(
                HistoricoUiState.Success(
                    nomePaciente = "Maria Oliveira",
                    total = 1,
                    consultas = consultas,
                ),
                viewModel.uiState.value,
            )
        }

    @Test
    fun `init usa fallback Paciente quando sessao e nula ou nome esta em branco`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val repository = FakeHistoricoRepository(ApiResult.Sucesso(emptyList()))

            val viewModelSemSessao = HistoricoViewModel(repository)
            advanceUntilIdle()
            assertEquals(
                HistoricoUiState.Success(
                    nomePaciente = "Paciente",
                    total = 0,
                    consultas = emptyList(),
                ),
                viewModelSemSessao.uiState.value,
            )

            SessionManager.salvarSessao(
                token = "token-valido",
                paciente = PacienteSessao(id = 2, nome = "   "),
            )
            val viewModelNomeEmBranco = HistoricoViewModel(repository)
            advanceUntilIdle()
            assertEquals(
                HistoricoUiState.Success(
                    nomePaciente = "Paciente",
                    total = 0,
                    consultas = emptyList(),
                ),
                viewModelNomeEmBranco.uiState.value,
            )
        }

    @Test
    fun `init transita de Loading para Error com mensagem da API e fallback quando em branco`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val repositoryErro = FakeHistoricoRepository(
                ApiResult.Erro(mensagem = "Falha de autenticação", statusCode = 401),
            )
            val viewModelErro = HistoricoViewModel(repositoryErro)
            assertEquals(HistoricoUiState.Loading, viewModelErro.uiState.value)

            advanceUntilIdle()
            assertEquals(HistoricoUiState.Error("Falha de autenticação"), viewModelErro.uiState.value)

            val repositoryMensagemBranca = FakeHistoricoRepository(
                ApiResult.Erro(mensagem = "   ", statusCode = 500),
            )
            val viewModelFallback = HistoricoViewModel(repositoryMensagemBranca)
            advanceUntilIdle()
            assertEquals(
                HistoricoUiState.Error("Não foi possível carregar o histórico de consultas."),
                viewModelFallback.uiState.value,
            )
        }

    @Test
    fun `recarregar atualiza de Error para Success passando por Loading`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val repository = FakeHistoricoRepository(
                ApiResult.Erro(mensagem = "Erro temporário"),
            )
            val viewModel = HistoricoViewModel(repository)
            advanceUntilIdle()
            assertEquals(HistoricoUiState.Error("Erro temporário"), viewModel.uiState.value)

            val consultas = listOf(
                ConsultaHistoricoItem(
                    id = 20,
                    profissionalNome = "Dra. Cristiane Cardoso",
                    dataFormatada = "24/09/2026",
                    situacao = "Atendido",
                ),
            )
            val gate = CompletableDeferred<Unit>()
            repository.gate = gate
            repository.resultado = ApiResult.Sucesso(consultas)

            viewModel.recarregar()
            runCurrent()
            assertEquals(HistoricoUiState.Loading, viewModel.uiState.value)

            gate.complete(Unit)
            advanceUntilIdle()
            assertEquals(
                HistoricoUiState.Success(
                    nomePaciente = "Paciente",
                    total = 1,
                    consultas = consultas,
                ),
                viewModel.uiState.value,
            )
        }

    @Test
    fun `factory cria HistoricoViewModel com o repository informado`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val consultas = listOf(
                ConsultaHistoricoItem(
                    id = 5,
                    profissionalNome = "Dr. João",
                    dataFormatada = "12/10/2026",
                    situacao = "Agendada",
                ),
            )
            val repository = FakeHistoricoRepository(ApiResult.Sucesso(consultas))

            val viewModel = HistoricoViewModel.factory(repository).create(HistoricoViewModel::class.java)
            advanceUntilIdle()

            assertEquals(
                HistoricoUiState.Success(
                    nomePaciente = "Paciente",
                    total = 1,
                    consultas = consultas,
                ),
                viewModel.uiState.value,
            )
        }
}
