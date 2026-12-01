package com.vezcerta.saudedigital.screens.perfil

import com.vezcerta.saudedigital.network.ApiResult
import com.vezcerta.saudedigital.network.PacienteSessao
import com.vezcerta.saudedigital.network.SessionStore
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class PerfilViewModelTest {

    @Test
    fun `mascararCpf oculta primeiros tres e ultimos dois digitos`() {
        assertEquals("***.456.789-**", mascararCpf("12345678900"))
        assertEquals("***.456.789-**", mascararCpf("123.456.789-00"))
    }

    @Test
    fun `mascararCpf retorna mascara padrao para entrada invalida`() {
        assertEquals("***.***.***-**", mascararCpf(""))
        assertEquals("***.***.***-**", mascararCpf("12345"))
        assertEquals("***.***.***-**", mascararCpf("***.***.***-**"))
    }

    @Test
    fun `iniciais extrai primeira letra do primeiro e ultimo nome`() {
        assertEquals("JS", iniciais("João da Silva"))
        assertEquals("MS", iniciais("  Maria   Souza  "))
        assertEquals("A", iniciais("Ana"))
        assertEquals("?", iniciais(""))
        assertEquals("?", iniciais("   "))
    }

    @Test
    fun `toPaciente mapeia todos os campos da sessao`() {
        val sessao = PacienteSessao(
            id = 42,
            nome = "Maria Oliveira",
            cpf = "98765432100",
            dataNascimento = "20/08/1992",
            email = "maria@email.com",
            telefone = "(88) 98888-0000",
            endereco = "Rua Tabelião Enéas, 100\nCentro, Quixadá – CE",
        )

        val paciente = sessao.toPaciente()

        assertEquals("Maria Oliveira", paciente.nome)
        assertEquals("Quixadá – CE", paciente.cidade)
        assertEquals("98765432100", paciente.cpf)
        assertEquals("20/08/1992", paciente.dataNascimento)
        assertEquals("maria@email.com", paciente.email)
        assertEquals("(88) 98888-0000", paciente.telefone)
        assertEquals("Rua Tabelião Enéas, 100\nCentro, Quixadá – CE", paciente.endereco)
    }

    @Test
    fun `toPaciente preenche campos nulos ou em branco com valores seguros`() {
        val sessao = PacienteSessao(
            id = 7,
            nome = "   ",
            cpf = null,
            dataNascimento = "",
            email = null,
            telefone = "   ",
            endereco = null,
        )

        val paciente = sessao.toPaciente()

        assertEquals("Paciente", paciente.nome)
        assertEquals("Quixadá – CE", paciente.cidade)
        assertEquals("***.***.***-**", paciente.cpf)
        assertEquals("Não informado", paciente.dataNascimento)
        assertEquals("Não informado", paciente.email)
        assertEquals("Não informado", paciente.telefone)
        assertEquals("Não informado", paciente.endereco)
    }

    @Test
    fun `extrairCidade extrai cidade apos ultima virgula ou usa fallback`() {
        assertEquals("Fortaleza – CE", extrairCidade("Av. Beira Mar, 500\nMeireles, Fortaleza – CE"))
        assertEquals("Quixadá – CE", extrairCidade("Rua José de Alencar, 245"))
        assertEquals("Quixadá – CE", extrairCidade(null))
        assertEquals("Quixadá – CE", extrairCidade("   "))
    }

    @Test
    fun `obterPerfil retorna PacienteExemplo quando nao autenticado e sem sessao em memoria`() =
        runBlocking {
            val fakeSessionStore = object : SessionStore {
                override fun salvarSessao(token: String, paciente: PacienteSessao) = Unit
                override fun tokenAtual(): String? = null
                override fun estaAutenticado(): Boolean = false
                override fun limparSessao() = Unit
            }

            val repository = PerfilRepositoryImpl(sessionStore = fakeSessionStore)
            val resultado = repository.obterPerfil()

            assertEquals(ApiResult.Sucesso(PacienteExemplo), resultado)
        }
}
