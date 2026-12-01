package com.vezcerta.saudedigital.screens.unidades

import com.vezcerta.saudedigital.testutil.MainDispatcherRule
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class UnidadesViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private class FakeUnidadesRepository(
        var provedor: () -> UnidadeSaude,
    ) : UnidadesRepository {
        var gate: CompletableDeferred<Unit>? = null

        override suspend fun obterUnidade(): UnidadeSaude {
            gate?.await()
            return provedor()
        }
    }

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
        assertEquals(-5.199216261062459, unidade.latitude, 1e-9)
        assertEquals(-39.29487487356034, unidade.longitude, 1e-9)
    }

    @Test
    fun `init transita de Loading para Success com unidade retornada`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val unidade = UnidadeSaude(
                nome = "UBS Campo Novo",
                cidade = "Quixadá-CE",
                ruaENumero = "Rua das Flores, 200",
                bairro = "Campo Novo",
                latitude = -4.97,
                longitude = -39.01,
            )
            val repository = FakeUnidadesRepository { unidade }

            val viewModel = UnidadesViewModel(repository)

            assertEquals(UnidadesUiState.Loading, viewModel.uiState.value)

            advanceUntilIdle()

            assertEquals(UnidadesUiState.Success(unidade), viewModel.uiState.value)
        }

    @Test
    fun `init transita de Loading para Error com mensagem da excecao`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val repository = FakeUnidadesRepository {
                throw IllegalStateException("Erro ao localizar unidade")
            }

            val viewModel = UnidadesViewModel(repository)

            assertEquals(UnidadesUiState.Loading, viewModel.uiState.value)

            advanceUntilIdle()

            assertEquals(
                UnidadesUiState.Error("Erro ao localizar unidade"),
                viewModel.uiState.value,
            )
        }

    @Test
    fun `init usa mensagem fallback quando excecao tem mensagem nula ou em branco`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModelNula = UnidadesViewModel(
                FakeUnidadesRepository { throw RuntimeException(null as String?) },
            )
            advanceUntilIdle()
            assertEquals(
                UnidadesUiState.Error("Não foi possível carregar os dados da unidade."),
                viewModelNula.uiState.value,
            )

            val viewModelBranca = UnidadesViewModel(
                FakeUnidadesRepository { throw RuntimeException("   ") },
            )
            advanceUntilIdle()
            assertEquals(
                UnidadesUiState.Error("Não foi possível carregar os dados da unidade."),
                viewModelBranca.uiState.value,
            )
        }

    @Test
    fun `recarregar atualiza de Error para Success passando por Loading`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val unidade = UnidadeSaude(
                nome = "UBS Centro",
                cidade = "Quixadá-CE",
                ruaENumero = "Rua Epitácio Pessoa, 1111",
                bairro = "Centro",
                latitude = -5.199216261062459,
                longitude = -39.29487487356034,
            )
            var deveFalhar = true
            val repository = FakeUnidadesRepository {
                if (deveFalhar) throw IllegalStateException("Falha inicial")
                unidade
            }

            val viewModel = UnidadesViewModel(repository)
            advanceUntilIdle()
            assertEquals(UnidadesUiState.Error("Falha inicial"), viewModel.uiState.value)

            val gate = CompletableDeferred<Unit>()
            repository.gate = gate
            deveFalhar = false

            viewModel.recarregar()
            runCurrent()
            assertEquals(UnidadesUiState.Loading, viewModel.uiState.value)

            gate.complete(Unit)
            advanceUntilIdle()
            assertEquals(UnidadesUiState.Success(unidade), viewModel.uiState.value)
        }

    @Test
    fun `factory cria UnidadesViewModel com o repository informado`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val unidade = UnidadeSaude(
                nome = "UBS São João",
                cidade = "Quixadá-CE",
                ruaENumero = "Av. Plácido Castelo, 500",
                bairro = "São João",
                latitude = -4.965,
                longitude = -39.015,
            )
            val repository = FakeUnidadesRepository { unidade }

            val viewModel = UnidadesViewModel.factory(repository).create(UnidadesViewModel::class.java)
            advanceUntilIdle()

            assertEquals(UnidadesUiState.Success(unidade), viewModel.uiState.value)
        }
}
