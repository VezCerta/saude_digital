package com.vezcerta.saudedigital.screens.historico

import com.vezcerta.saudedigital.network.ApiResult
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HistoricoViewModelTest {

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
}
