package com.vezcerta.saudedigital.screens.historico

/** DTO do profissional retornado em `GET paciente/consultas`. */
data class ProfissionalHistoricoDto(
    val id: Int = 0,
    val nome: String = "",
    val cargo: String? = null,
)

/** DTO de cada consulta retornada em `GET paciente/consultas`. */
data class ConsultaHistoricoDto(
    val id: Int = 0,
    val profissional: ProfissionalHistoricoDto? = null,
    val data: String? = null,
    val situacao: String = "",
)

/** Envelope de resposta de `GET paciente/consultas`. */
data class HistoricoResponseDto(
    val total: Int = 0,
    val consultas: List<ConsultaHistoricoDto> = emptyList(),
)

/** Modelo pronto para exibição na lista de histórico de consultas. */
data class ConsultaHistoricoItem(
    val id: Int,
    val profissionalNome: String,
    val dataFormatada: String,
    val situacao: String,
)

/**
 * Converte uma data ISO (`2026-09-24T13:00:00.000Z` ou `2026-09-24`) para `dd/MM/yyyy`
 * em Kotlin puro. Retorna `"Data não informada"` caso a entrada seja nula ou inválida.
 */
internal fun formatarDataConsulta(iso: String?): String {
    if (iso.isNullOrBlank()) return "Data não informada"
    val parteData = iso.trim().substringBefore('T').substringBefore(' ')
    val partes = parteData.split('-')
    if (partes.size != 3) return "Data não informada"

    val (ano, mes, dia) = partes
    val formatoValido = ano.length == 4 &&
        mes.length == 2 &&
        dia.length == 2 &&
        ano.all { it.isDigit() } &&
        mes.all { it.isDigit() } &&
        dia.all { it.isDigit() }
    if (!formatoValido) return "Data não informada"

    val mesNum = mes.toIntOrNull() ?: return "Data não informada"
    val diaNum = dia.toIntOrNull() ?: return "Data não informada"
    if (mesNum !in 1..12 || diaNum !in 1..31) return "Data não informada"

    return "$dia/$mes/$ano"
}

/** Mapeia o DTO da API para o item de exibição da UI. */
internal fun ConsultaHistoricoDto.toItem(): ConsultaHistoricoItem = ConsultaHistoricoItem(
    id = id,
    profissionalNome = profissional?.nome?.trim()?.takeIf { it.isNotBlank() }
        ?: "Profissional não informado",
    dataFormatada = formatarDataConsulta(data),
    situacao = situacao.trim().ifBlank { "Não informada" },
)
