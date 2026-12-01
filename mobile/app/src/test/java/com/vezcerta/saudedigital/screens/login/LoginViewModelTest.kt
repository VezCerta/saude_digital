package com.vezcerta.saudedigital.screens.login

import com.vezcerta.saudedigital.network.PacienteSessao
import com.vezcerta.saudedigital.testutil.MainDispatcherRule
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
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
class LoginViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private class FakeLoginRepository(
        private val onEntrar: suspend (login: String, senha: String) -> LoginResult = { _, _ ->
            LoginResult.Sucesso(
                LoginResponse(
                    accessToken = "token-teste",
                    paciente = PacienteSessao(id = 1, nome = "Maria Silva"),
                ),
            )
        },
    ) : LoginRepository {
        var chamadas: Int = 0
            private set
        var ultimoLogin: String? = null
            private set
        var ultimaSenha: String? = null
            private set

        override suspend fun entrar(login: String, senha: String): LoginResult {
            chamadas++
            ultimoLogin = login
            ultimaSenha = senha
            return onEntrar(login, senha)
        }
    }

    @Test
    fun `rejeita identificador vazio ou invalido`() {
        assertNotNull(LoginViewModel.validarIdentificador(""))
        assertNotNull(LoginViewModel.validarIdentificador("   "))
        assertNotNull(LoginViewModel.validarIdentificador("email-invalido"))
        assertNotNull(LoginViewModel.validarIdentificador("abc@"))
        assertNotNull(LoginViewModel.validarIdentificador("1234567890"))
    }

    @Test
    fun `aceita email valido e cpf com ou sem pontuacao`() {
        assertNull(LoginViewModel.validarIdentificador("paciente@exemplo.com"))
        assertNull(LoginViewModel.validarIdentificador("12345678901"))
        assertNull(LoginViewModel.validarIdentificador("123.456.789-01"))
    }

    @Test
    fun `valida senha vazia e nao vazia`() {
        assertNotNull(LoginViewModel.validarSenha(""))
        assertNull(LoginViewModel.validarSenha("123456"))
    }

    @Test
    fun `extrai mensagem de erro de string ou lista do NestJS`() {
        assertEquals(
            "CPF/e-mail ou senha inválidos",
            ApiErrorResponse(message = "CPF/e-mail ou senha inválidos").mensagemLegivel(),
        )
        assertEquals(
            "Erro 1\nErro 2",
            ApiErrorResponse(message = listOf("Erro 1", "Erro 2")).mensagemLegivel(),
        )
        assertNull(ApiErrorResponse(message = "   ").mensagemLegivel())
        assertNull(ApiErrorResponse(message = null).mensagemLegivel())
    }

    @Test
    fun `digitacao limpa erros de campo e erroGeral e alterna visibilidade da senha`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = LoginViewModel(
                FakeLoginRepository { _, _ -> LoginResult.Erro("Credenciais inválidas") },
            )

            // Gera erroIdentificador e erroSenha por validacao
            viewModel.entrar()
            assertNotNull(viewModel.uiState.value.erroIdentificador)
            assertNotNull(viewModel.uiState.value.erroSenha)

            viewModel.onIdentificadorChange("maria@exemplo.com")
            assertEquals("maria@exemplo.com", viewModel.uiState.value.identificador)
            assertNull(viewModel.uiState.value.erroIdentificador)
            assertNotNull(viewModel.uiState.value.erroSenha)

            viewModel.onSenhaChange("123456")
            assertEquals("123456", viewModel.uiState.value.senha)
            assertNull(viewModel.uiState.value.erroSenha)

            // Gera erroGeral via repository
            viewModel.entrar()
            advanceUntilIdle()
            assertEquals("Credenciais inválidas", viewModel.uiState.value.erroGeral)

            viewModel.onIdentificadorChange("outro@exemplo.com")
            assertNull(viewModel.uiState.value.erroGeral)

            // Gera erroGeral novamente e limpa ao digitar senha
            viewModel.entrar()
            advanceUntilIdle()
            assertEquals("Credenciais inválidas", viewModel.uiState.value.erroGeral)

            viewModel.onSenhaChange("novaSenha")
            assertNull(viewModel.uiState.value.erroGeral)

            // Alterna visibilidade da senha
            assertFalse(viewModel.uiState.value.senhaVisivel)
            viewModel.onAlternarVisibilidadeSenha()
            assertTrue(viewModel.uiState.value.senhaVisivel)
            viewModel.onAlternarVisibilidadeSenha()
            assertFalse(viewModel.uiState.value.senhaVisivel)
        }

    @Test
    fun `validacao invalida bloqueia chamada ao repository e preenche erros de campo`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val fakeRepo = FakeLoginRepository()
            val viewModel = LoginViewModel(fakeRepo)

            viewModel.onIdentificadorChange("email-invalido")
            viewModel.onSenhaChange("")
            viewModel.entrar()
            advanceUntilIdle()

            assertEquals(0, fakeRepo.chamadas)
            assertNotNull(viewModel.uiState.value.erroIdentificador)
            assertNotNull(viewModel.uiState.value.erroSenha)
            assertFalse(viewModel.uiState.value.carregando)

            viewModel.onIdentificadorChange("12345678901")
            viewModel.entrar()
            advanceUntilIdle()

            assertEquals(0, fakeRepo.chamadas)
            assertNull(viewModel.uiState.value.erroIdentificador)
            assertNotNull(viewModel.uiState.value.erroSenha)
        }

    @Test
    fun `entrar valido faz trim no identificador marca carregando e emite evento em sucesso`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val respostaDeferred = CompletableDeferred<LoginResult>()
            val fakeRepo = FakeLoginRepository { _, _ -> respostaDeferred.await() }
            val viewModel = LoginViewModel(fakeRepo)
            val eventos = mutableListOf<LoginEvent>()

            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.events.collect { eventos.add(it) }
            }

            viewModel.onIdentificadorChange("  maria@exemplo.com  ")
            viewModel.onSenhaChange("senha123")
            viewModel.entrar()
            runCurrent()

            assertTrue(viewModel.uiState.value.carregando)
            assertNull(viewModel.uiState.value.erroGeral)
            assertEquals("maria@exemplo.com", fakeRepo.ultimoLogin)
            assertEquals("senha123", fakeRepo.ultimaSenha)

            respostaDeferred.complete(
                LoginResult.Sucesso(
                    LoginResponse(
                        accessToken = "token-ok",
                        paciente = PacienteSessao(id = 1, nome = "Maria"),
                    ),
                ),
            )
            advanceUntilIdle()

            assertFalse(viewModel.uiState.value.carregando)
            assertEquals("", viewModel.uiState.value.senha)
            assertNull(viewModel.uiState.value.erroGeral)
            assertEquals(listOf(LoginEvent.LoginRealizado), eventos)
        }

    @Test
    fun `entrar com erro define erroGeral preserva senha e nao emite evento`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val fakeRepo = FakeLoginRepository { _, _ ->
                LoginResult.Erro("E-mail/CPF ou senha inválidos.")
            }
            val viewModel = LoginViewModel(fakeRepo)
            val eventos = mutableListOf<LoginEvent>()

            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.events.collect { eventos.add(it) }
            }

            viewModel.onIdentificadorChange("maria@exemplo.com")
            viewModel.onSenhaChange("senhaErrada")
            viewModel.entrar()
            advanceUntilIdle()

            assertFalse(viewModel.uiState.value.carregando)
            assertEquals("E-mail/CPF ou senha inválidos.", viewModel.uiState.value.erroGeral)
            assertEquals("senhaErrada", viewModel.uiState.value.senha)
            assertTrue(eventos.isEmpty())
        }

    @Test
    fun `duplo clique enquanto carregando e ignorado`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val respostaDeferred = CompletableDeferred<LoginResult>()
            val fakeRepo = FakeLoginRepository { _, _ -> respostaDeferred.await() }
            val viewModel = LoginViewModel(fakeRepo)

            viewModel.onIdentificadorChange("12345678901")
            viewModel.onSenhaChange("123456")

            viewModel.entrar()
            runCurrent()
            assertTrue(viewModel.uiState.value.carregando)

            viewModel.entrar()
            runCurrent()
            assertEquals(1, fakeRepo.chamadas)

            respostaDeferred.complete(
                LoginResult.Sucesso(
                    LoginResponse(
                        accessToken = "token-ok",
                        paciente = PacienteSessao(id = 1, nome = "Maria"),
                    ),
                ),
            )
            advanceUntilIdle()

            assertEquals(1, fakeRepo.chamadas)
            assertFalse(viewModel.uiState.value.carregando)
        }

    @Test
    fun `factory cria LoginViewModel usando repository informado`() =
        runTest(mainDispatcherRule.testDispatcher) {
            val fakeRepo = FakeLoginRepository()
            val viewModel = LoginViewModel.factory(fakeRepo).create(LoginViewModel::class.java)

            viewModel.onIdentificadorChange("maria@exemplo.com")
            viewModel.onSenhaChange("123456")
            viewModel.entrar()
            advanceUntilIdle()

            assertEquals(1, fakeRepo.chamadas)
            assertEquals("maria@exemplo.com", fakeRepo.ultimoLogin)
        }
}
