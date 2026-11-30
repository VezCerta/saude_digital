package com.vezcerta.saudedigital.screens.cadastro

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CadastroViewModelTest {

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
    fun `atualizacao sincrona de campos e limpeza de formulario no viewmodel`() {
        val viewModel = CadastroViewModel(CadastroRepositoryImpl())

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
    fun `repository stub retorna sucesso`() = runBlocking {
        val repository = CadastroRepositoryImpl()
        val dados = CadastroDados(
            nome = "Maria da Silva",
            cpf = "12345678901",
            cartaoSus = "123456789012345",
            email = "maria@exemplo.com",
            senha = "123456",
        )

        val resultado = repository.cadastrar(dados)

        assertEquals(CadastroResult.Sucesso, resultado)
    }
}
