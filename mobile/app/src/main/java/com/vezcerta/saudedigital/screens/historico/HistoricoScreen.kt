package com.vezcerta.saudedigital.screens.historico

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.EventNote
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vezcerta.saudedigital.ui.theme.ThemeBackground
import com.vezcerta.saudedigital.ui.theme.ThemeBlue
import com.vezcerta.saudedigital.ui.theme.ThemeCardBorder
import com.vezcerta.saudedigital.ui.theme.ThemeLightBlue
import com.vezcerta.saudedigital.ui.theme.ThemeSurface
import com.vezcerta.saudedigital.ui.theme.ThemeTextPrimary
import com.vezcerta.saudedigital.ui.theme.ThemeTextSecondary
import com.vezcerta.saudedigital.ui.theme.VezCertaTheme

private val BadgeAtendidoFundo = Color(0xFFE8F5E9)
private val BadgeAtendidoTexto = Color(0xFF1B7A43)
private val BadgeDesistiuFundo = Color(0xFFFEF3E2)
private val BadgeDesistiuTexto = Color(0xFF9A5B13)

private data class SituacaoCores(
    val fundo: Color,
    val texto: Color,
)

private fun coresSituacao(situacao: String): SituacaoCores = when (situacao.trim()) {
    "Atendido" -> SituacaoCores(fundo = BadgeAtendidoFundo, texto = BadgeAtendidoTexto)
    "Desistiu" -> SituacaoCores(fundo = BadgeDesistiuFundo, texto = BadgeDesistiuTexto)
    else -> SituacaoCores(fundo = ThemeLightBlue, texto = ThemeBlue)
}

@Composable
fun HistoricoScreen(
    viewModel: HistoricoViewModel,
    onVoltar: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    HistoricoContent(
        uiState = uiState,
        onVoltar = onVoltar,
        onRecarregar = viewModel::recarregar,
        modifier = modifier,
    )
}

@Composable
fun HistoricoContent(
    uiState: HistoricoUiState,
    onVoltar: () -> Unit,
    onRecarregar: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ThemeBackground)
            .padding(horizontal = 24.dp, vertical = 16.dp),
    ) {
        LinkVoltarPerfil(onVoltar = onVoltar)

        when (uiState) {
            HistoricoUiState.Loading -> {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = ThemeBlue)
                }
            }

            is HistoricoUiState.Error -> {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Text(
                            text = uiState.mensagem,
                            color = ThemeTextSecondary,
                            fontSize = 15.sp,
                            textAlign = TextAlign.Center,
                        )
                        Button(
                            onClick = onRecarregar,
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ThemeBlue,
                                contentColor = Color.White,
                            ),
                        ) {
                            Text(
                                text = "Tentar novamente",
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }

            is HistoricoUiState.Success -> {
                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "Histórico de consultas",
                    color = ThemeTextPrimary,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "Consultas de ${uiState.nomePaciente}",
                    color = ThemeTextSecondary,
                    fontSize = 15.sp,
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val textoTotal = if (uiState.total == 1) {
                        "1 consulta"
                    } else {
                        "${uiState.total} consultas"
                    }
                    Text(
                        text = textoTotal,
                        color = ThemeBlue,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Mais recentes primeiro",
                        color = ThemeTextSecondary,
                        fontSize = 13.sp,
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (uiState.consultas.isEmpty()) {
                    EstadoListaVazia(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 16.dp),
                    ) {
                        itemsIndexed(
                            items = uiState.consultas,
                            key = { index, item -> "${item.id}-$index" },
                        ) { _, consulta ->
                            CartaoConsultaHistorico(consulta = consulta)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LinkVoltarPerfil(
    onVoltar: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onVoltar)
            .padding(vertical = 4.dp, horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "Voltar para Meu perfil",
            tint = ThemeBlue,
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = "Meu perfil",
            color = ThemeBlue,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun CartaoConsultaHistorico(
    consulta: ConsultaHistoricoItem,
    modifier: Modifier = Modifier,
) {
    val cores = coresSituacao(consulta.situacao)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = ThemeSurface,
        border = BorderStroke(1.dp, ThemeCardBorder),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
        ) {
            Text(
                text = consulta.profissionalNome,
                color = ThemeTextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "Data da consulta",
                        color = ThemeTextSecondary,
                        fontSize = 12.sp,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = consulta.dataFormatada,
                        color = ThemeTextPrimary,
                        fontSize = 15.sp,
                    )
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = cores.fundo,
                ) {
                    Text(
                        text = consulta.situacao,
                        color = cores.texto,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun EstadoListaVazia(
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = ThemeSurface,
            border = BorderStroke(1.dp, ThemeCardBorder),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.EventNote,
                    contentDescription = null,
                    tint = ThemeBlue,
                    modifier = Modifier.size(36.dp),
                )
                Text(
                    text = "Nenhuma consulta encontrada",
                    color = ThemeTextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = "Quando você realizar atendimentos na unidade, eles aparecerão aqui.",
                    color = ThemeTextSecondary,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun HistoricoScreenPreview() {
    VezCertaTheme {
        HistoricoContent(
            uiState = HistoricoUiState.Success(
                nomePaciente = "João da Silva",
                total = 4,
                consultas = listOf(
                    ConsultaHistoricoItem(
                        id = 1,
                        profissionalNome = "Dra. Cristiane Cardoso",
                        dataFormatada = "24/09/2026",
                        situacao = "Atendido",
                    ),
                    ConsultaHistoricoItem(
                        id = 2,
                        profissionalNome = "Dr. Márcio Gomes",
                        dataFormatada = "10/09/2026",
                        situacao = "Desistiu",
                    ),
                    ConsultaHistoricoItem(
                        id = 3,
                        profissionalNome = "Dr. Márcio Gomes",
                        dataFormatada = "21/08/2026",
                        situacao = "Atendido",
                    ),
                    ConsultaHistoricoItem(
                        id = 4,
                        profissionalNome = "Dra. Cristiane Cardoso",
                        dataFormatada = "06/08/2026",
                        situacao = "Desistiu",
                    ),
                ),
            ),
            onVoltar = {},
        )
    }
}
