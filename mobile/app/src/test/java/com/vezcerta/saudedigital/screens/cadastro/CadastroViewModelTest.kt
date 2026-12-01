package com.vezcerta.saudedigital.screens.cadastro

import com.vezcerta.saudedigital.testutil.MainDispatcherRule
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CadastroViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private class FakeCadastroRepository(
        private val resultado: CadastroResult = CadastroResult.Sucesso,
        private val onCadastrar: (suspend (CadastroDados) -> CadastroResult)? = null,
    ) : CadastroRepository {
        var ultimoEnvio: CadastroDados? = null
            private set
        var chamadas: Int = 0
            private set

        override suspend fun cadastrar(dados: CadastroDados): CadastroResult {
            chamadas++
            ultimoEnvio = dados
            return onCadastrar?.invoke(dados) ?: resultado
        }
    }

    private fun preencherFormularioValido(
        viewModel: CadastroViewModel,
        nome: String = "Maria da Silva",
        cpf: String = "12345678901",
        cartaoSus: String = "123456789012345",
        email: String = "maria@exemplo.com",
        senha: String = "123456",
    ) {
        viewModel.onNomeChange(nome)
        viewModel.onCpfChange(cpf)
        viewModel.onCartaoSusChange(cartaoSus)
        viewModel.onEmailChange(email)
        viewModel.onSenhaChange(senha)
    }

    @Test
    fun `rejeita nome vazio ou em branco e aceita nome valido`() {
        assertNotNull(CadastroViewModel.validarNome(""))
        assertNotNull(CadastroViewModel.validarNome("   "))
        assertNull(CadastroViewModel.validarNome("Maria da Silva"))
    }

    @Test
    fun `valida cpf com exatamente 11 digitos numericos`() {
        assertNotNull(CadastroViewModel.validarCpf(""))
        assertNotNull(CadastroViewModel.validarCpf("1234567890"))
        assertNotNull(CadastroViewModel.validarCpf("123456789012"))
        assertNotNull(CadastroViewModel.validarCpf("1234567890a"))
        assertNull(CadastroViewModel.validarCpf("12345678901"))
    }

    @Test
    fun `valida cartao sus com exatamente 15 digitos numericos`() {
        assertNotNull(CadastroViewModel.validarCartaoSus(""))
        assertNotNull(CadastroViewModel.validarCartaoSus("12345678901234"))
        assertNotNull(CadastroViewModel.validarCartaoSus("1234567890123456"))
        assertNotNull(CadastroViewModel.validarCartaoSus("12345678901234a"))
        assertNull(CadastroViewModel.validarCartaoSus("123456789012345"))
    }

    @Test
    fun `valida email vazio, invalido e valido`() {
        assertNotNull(CadastroViewModel.validarEmail(""))
        assertNotNull(CadastroViewModel.validarEmail("   "))
        assertNotNull(CadastroViewModel.validarEmail("email-invalido"))
        assertNotNull(CadastroViewModel.validarEmail("usuario@"))
        assertNotNull(CadastroViewModel.validarEmail("usuario@dominio"))
        assertNull(CadastroViewModel.validarEmail("paciente@exemplo.com"))
        assertNull(CadastroViewModel.validarEmail("  paciente@exemplo.com.br  "))
    }

    @Test
    fun `valida senha com minimo de 6 caracteres`() {
        assertNotNull(CadastroViewModel.validarSenha(""))
        assertNotNull(CadastroViewModel.validarSenha("12345"))
        assertNull(CadastroViewModel.validarSenha("123456"))
        assertNull(CadastroViewModel.validarSenha("senhaSegura123"))
    }

    @Test
    fun `converte CadastroDados para CadastroRequest mapeando cpf para identificador`() {
        val dados = CadastroDados(
            nome = "Maria da Silva",
            cpf = "12345678901",
            cartaoSus = "123456789012345",
            email = "maria@exemplo.com",
            senha = "123456",
        )

        val request = dados.toRequest()

        assertEquals(
            CadastroRequest(
                nome = "Maria da Silva",
                identificador = "12345678901",
                cartaoSus = "123456789012345",
                email = "maria@exemplo.com",
                senha = "123456",
            ),
            request,
        )
    }

    @Test
    fun `atualizacao sincrona de campos e limpeza de formulario no viewmodel`() {
        val viewModel = CadastroViewModel(FakeCadastroRepository())

        viewModel.onNomeChange("Maria da Silva")
        viewModel.onCpfChange("123.456.789-01extra")
        viewModel.onCartaoSusChange("123456789012345999")
        viewModel.onEmailChange("maria@exemplo.com")
        viewModel.onSenhaChange("123456")
        viewModel.onAlternarVisibilidadeSenha()

        val preenchido = viewModel.uiState.value
        assertEquals("Maria da Silva", preenchido.nome)
        assertEquals("12345678901", preenchido.cpf)
        assertEquals("123456789012345", preenchido.cartaoSus)
        assertEquals("maria@exemplo.com", preenchido.email)
        assertEquals("123456", preenchido.senha)
        assertTrue(preenchido.senhaVisivel)

        viewModel.limparFormulario()

        val limpo = viewModel.uiState.value
        assertEquals(CadastroUiState(), limpo)
        assertFalse(limpo.senhaVisivel)
        assertFalse(limpo.carregando)
    }

    @Test
    fun `fake repository retorna sucesso e registra payload enviado`() = runBlocking {
        val repository = FakeCadastroRepository(CadastroResult.Sucesso)
        val dados = CadastroDados(
            nome = "Maria da Silva",
            cpf = "12345678901",
            cartaoSus = "123456789012345",
            email = "maria@exemplo.com",
            senha = "123456",
        )

        val resultado = repository.cadastrar(dados)

        assertEquals(CadastroResult.Sucesso, resultado)
        assertEquals(dados, repository.ultimoEnvio)
    }

    @Test
    fun `fake repository propaga erro de conflito`() = runBlocking {
        val erroEsperado = CadastroResult.Erro("CPF, e-mail ou Cartão SUS já cadastrado")
        val repository = FakeCadastroRepository(erroEsperado)
        val dados = CadastroDados(
            nome = "Maria da Silva",
            cpf = "12345678901",
            cartaoSus = "123456789012345",
            email = "maria@exemplo.com",
            senha = "123456",
        )

        val resultado = repository.cadastrar(dados)

        assertEquals(erroEsperado, resultado)
    }

    @Test
    fun `formulario invalido preenche erros de campo sem chamar repository`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val fakeRepo = FakeCadastroRepository()
            val viewModel = CadastroViewModel(fakeRepo)

            viewModel.efetuarCadastro()
            advanceUntilIdle()

            val estadoVazio = viewModel.uiState.value
            assertEquals(0, fakeRepo.chamadas)
            assertFalse(estadoVazio.carregando)
            assertNotNull(estadoVazio.erroNome)
            assertNotNull(estadoVazio.erroCpf)
            assertNotNull(estadoVazio.erroSus)
            assertNotNull(estadoVazio.erroEmail)
            assertNotNull(estadoVazio.erroSenha)

            preencherFormularioValido(viewModel, senha = "123")
            viewModel.efetuarCadastro()
            advanceUntilIdle()

            val estadoSenhaCurta = viewModel.uiState.value
            assertEquals(0, fakeRepo.chamadas)
            assertNull(estadoSenhaCurta.erroNome)
            assertNull(estadoSenhaCurta.erroCpf)
            assertNull(estadoSenhaCurta.erroSus)
            assertNull(estadoSenhaCurta.erroEmail)
            assertNotNull(estadoSenhaCurta.erroSenha)
        }

    @Test
    fun `digitacao limpa erro do campo correspondente e erroGeral`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val fakeRepo = FakeCadastroRepository(
                CadastroResult.Erro("CPF já cadastrado."),
            )
            val viewModel = CadastroViewModel(fakeRepo)

            // Gera todos os erros de validacao
            viewModel.efetuarCadastro()
            assertNotNull(viewModel.uiState.value.erroNome)
            assertNotNull(viewModel.uiState.value.erroCpf)
            assertNotNull(viewModel.uiState.value.erroSus)
            assertNotNull(viewModel.uiState.value.erroEmail)
            assertNotNull(viewModel.uiState.value.erroSenha)

            viewModel.onNomeChange("Maria")
            assertNull(viewModel.uiState.value.erroNome)
            assertNotNull(viewModel.uiState.value.erroCpf)

            viewModel.onCpfChange("12345678901")
            assertNull(viewModel.uiState.value.erroCpf)
            assertNotNull(viewModel.uiState.value.erroSus)

            viewModel.onCartaoSusChange("123456789012345")
            assertNull(viewModel.uiState.value.erroSus)
            assertNotNull(viewModel.uiState.value.erroEmail)

            viewModel.onEmailChange("maria@exemplo.com")
            assertNull(viewModel.uiState.value.erroEmail)
            assertNotNull(viewModel.uiState.value.erroSenha)

            viewModel.onSenhaChange("123456")
            assertNull(viewModel.uiState.value.erroSenha)

            // Gera erroGeral e verifica limpeza ao editar cada campo
            val acoesDeEdicao: List<(CadastroViewModel) -> Unit> = listOf(
                { vm -> vm.onNomeChange("Maria Silva") },
                { vm -> vm.onCpfChange("10987654321") },
                { vm -> vm.onCartaoSusChange("543210987654321") },
                { vm -> vm.onEmailChange("maria2@exemplo.com") },
                { vm -> vm.onSenhaChange("654321") },
            )

            for (editarCampo in acoesDeEdicao) {
                viewModel.efetuarCadastro()
                advanceUntilIdle()
                assertEquals("CPF já cadastrado.", viewModel.uiState.value.erroGeral)

                editarCampo(viewModel)
                assertNull(viewModel.uiState.value.erroGeral)
            }
        }

    @Test
    fun `efetuarCadastro valido faz trim em nome e email marca carregando e reseta estado em sucesso`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val respostaDeferred = CompletableDeferred<CadastroResult>()
            val fakeRepo = FakeCadastroRepository { _ -> respostaDeferred.await() }
            val viewModel = CadastroViewModel(fakeRepo)
            val eventos = mutableListOf<CadastroEvent>()

            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.events.collect { eventos.add(it) }
            }

            preencherFormularioValido(
                viewModel = viewModel,
                nome = "  Maria da Silva  ",
                email = "  maria@exemplo.com  ",
            )
            viewModel.efetuarCadastro()
            runCurrent()

            assertTrue(viewModel.uiState.value.carregando)
            assertNull(viewModel.uiState.value.erroGeral)
            assertEquals(
                CadastroDados(
                    nome = "Maria da Silva",
                    cpf = "12345678901",
                    cartaoSus = "123456789012345",
                    email = "maria@exemplo.com",
                    senha = "123456",
                ),
                fakeRepo.ultimoEnvio,
            )

            respostaDeferred.complete(CadastroResult.Sucesso)
            advanceUntilIdle()

            assertEquals(CadastroUiState(), viewModel.uiState.value)
            assertEquals(listOf(CadastroEvent.CadastroRealizado), eventos)
        }

    @Test
    fun `efetuarCadastro com erro define erroGeral mantendo campos preenchidos e sem emitir evento`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val fakeRepo = FakeCadastroRepository(
                CadastroResult.Erro("CPF, e-mail ou Cartão SUS já cadastrado."),
            )
            val viewModel = CadastroViewModel(fakeRepo)
            val eventos = mutableListOf<CadastroEvent>()

            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.events.collect { eventos.add(it) }
            }

            preencherFormularioValido(viewModel)
            viewModel.efetuarCadastro()
            advanceUntilIdle()

            val estado = viewModel.uiState.value
            assertFalse(estado.carregando)
            assertEquals("CPF, e-mail ou Cartão SUS já cadastrado.", estado.erroGeral)
            assertEquals("Maria da Silva", estado.nome)
            assertEquals("12345678901", estado.cpf)
            assertEquals("123456789012345", estado.cartaoSus)
            assertEquals("maria@exemplo.com", estado.email)
            assertEquals("123456", estado.senha)
            assertTrue(eventos.isEmpty())
        }

    @Test
    fun `duplo clique enquanto carregando e ignorado`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val respostaDeferred = CompletableDeferred<CadastroResult>()
            val fakeRepo = FakeCadastroRepository { _ -> respostaDeferred.await() }
            val viewModel = CadastroViewModel(fakeRepo)

            preencherFormularioValido(viewModel)
            viewModel.efetuarCadastro()
            runCurrent()

            assertTrue(viewModel.uiState.value.carregando)

            viewModel.efetuarCadastro()
            runCurrent()
            assertEquals(1, fakeRepo.chamadas)

            respostaDeferred.complete(CadastroResult.Sucesso)
            advanceUntilIdle()

            assertEquals(1, fakeRepo.chamadas)
            assertFalse(viewModel.uiState.value.carregando)
        }

    @Test
    fun `factory cria CadastroViewModel usando repository informado`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val fakeRepo = FakeCadastroRepository()
            val viewModel = CadastroViewModel.factory(fakeRepo).create(CadastroViewModel::class.java)

            preencherFormularioValido(viewModel)
            viewModel.efetuarCadastro()
            advanceUntilIdle()

            assertEquals(1, fakeRepo.chamadas)
            assertNotNull(fakeRepo.ultimoEnvio)
        }
}
