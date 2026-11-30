package com.vezcerta.saudedigital.screens.fila

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vezcerta.saudedigital.ui.theme.VezCertaTheme

@Composable
fun getDoctorIcon(silhouetteColor: Color, stethoscopeColor: Color): ImageVector {
    return remember(silhouetteColor, stethoscopeColor) {
        ImageVector.Builder(
            name = "Doctor",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(silhouetteColor)) {
                moveTo(12f, 3f)
                arcTo(4f, 4f, 0f, isMoreThanHalf = false, isPositiveArc = true, 12f, 11f)
                arcTo(4f, 4f, 0f, isMoreThanHalf = false, isPositiveArc = true, 12f, 3f)
                close()
                moveTo(12f, 13f)
                curveTo(7.33f, 13f, 2f, 15.33f, 2f, 20f)
                lineTo(2f, 22f)
                lineTo(22f, 22f)
                lineTo(22f, 20f)
                curveTo(22f, 15.33f, 16.67f, 13f, 12f, 13f)
                close()
            }
            path(
                stroke = SolidColor(stethoscopeColor),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8.5f, 15f)
                curveTo(8.5f, 18.5f, 15.5f, 18.5f, 15.5f, 15f)
                moveTo(12f, 17.5f)
                lineTo(12f, 19f)
            }
            path(fill = SolidColor(stethoscopeColor)) {
                moveTo(12f, 21.5f)
                arcTo(1.5f, 1.5f, 0f, isMoreThanHalf = false, isPositiveArc = true, 12f, 18.5f)
                arcTo(1.5f, 1.5f, 0f, isMoreThanHalf = false, isPositiveArc = true, 12f, 21.5f)
                close()
            }
        }.build()
    }
}

@Composable
fun FilaScreen(
    viewModel: FilaViewModel,
    modifier: Modifier = Modifier,
    onSolicitarCancelamento: () -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    FilaContent(
        uiState = uiState,
        onSelecionarAba = viewModel::mudarFila,
        onSolicitarCancelamento = onSolicitarCancelamento,
        onRecarregar = {
            if (uiState.abas.isEmpty()) {
                viewModel.carregarAbas()
            } else {
                viewModel.mudarFila(uiState.selectedTabIndex)
            }
        },
        modifier = modifier,
    )
}

@Composable
fun FilaContent(
    uiState: FilaUiState,
    onSelecionarAba: (Int) -> Unit,
    onSolicitarCancelamento: () -> Unit,
    onRecarregar: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val nomesAbas = uiState.nomesAbas

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        if (nomesAbas.isNotEmpty()) {
            val safeSelectedIndex = uiState.selectedTabIndex.coerceIn(0, nomesAbas.lastIndex)
            PrimaryTabRow(
                selectedTabIndex = safeSelectedIndex,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.primary
            ) {
                nomesAbas.forEachIndexed { index, title ->
                    val isSelected = safeSelectedIndex == index
                    Tab(
                        selected = isSelected,
                        onClick = { onSelecionarAba(index) },
                        text = {
                            Text(
                                text = title,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = getDoctorIcon(
                    silhouetteColor = MaterialTheme.colorScheme.onBackground,
                    stethoscopeColor = MaterialTheme.colorScheme.background
                ),
                contentDescription = null,
                modifier = Modifier.size(48.dp),
                tint = Color.Unspecified
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(
                    text = "Fila ativa",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = uiState.profissionalAtual,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        when {
            uiState.carregando -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }

            uiState.erro != null -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = uiState.erro,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center
                        )
                        OutlinedButton(onClick = onRecarregar) {
                            Text(text = "Tentar novamente")
                        }
                    }
                }
            }

            else -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(8.dp))
                        .padding(vertical = 8.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Posição",
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.width(80.dp)
                            )
                            Text(
                                text = "Nome",
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(MaterialTheme.colorScheme.outlineVariant)
                        )

                        LazyColumn(modifier = Modifier.weight(1f, fill = false)) {
                            itemsIndexed(uiState.fila) { index, paciente ->
                                val isUsuario = paciente.isUsuario
                                val bgColor =
                                    if (isUsuario) MaterialTheme.colorScheme.primaryContainer else Color.Transparent

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(bgColor)
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${index + 1}º",
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.width(80.dp),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = paciente.nome,
                                        modifier = Modifier.weight(1f),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (isUsuario) {
                                        Box(
                                            modifier = Modifier
                                                .background(
                                                    MaterialTheme.colorScheme.primary,
                                                    RoundedCornerShape(12.dp)
                                                )
                                                .padding(horizontal = 12.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = "Você",
                                                color = MaterialTheme.colorScheme.onPrimary,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(1.dp)
                                        .background(MaterialTheme.colorScheme.outlineVariant)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.weight(1f))
            }
        }

        OutlinedButton(
            onClick = onSolicitarCancelamento,
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .height(48.dp),
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.error
            )
        ) {
            Text(
                text = "Solicitar Cancelamento de Consulta",
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

data class PacienteFila(val nome: String, val isUsuario: Boolean)

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun FilaScreenPreview() {
    VezCertaTheme {
        FilaContent(
            uiState = FilaUiState(
                abas = mapOf(
                    "prof-1" to "Dr. João Silva",
                    "prof-2" to "Dra. Maria Souza",
                ),
                selectedTabIndex = 0,
                fila = listOf(
                    PacienteFila(nome = "Ana Paula", isUsuario = false),
                    PacienteFila(nome = "Carlos Eduardo", isUsuario = true),
                    PacienteFila(nome = "Mariana Lima", isUsuario = false),
                ),
            ),
            onSelecionarAba = {},
            onSolicitarCancelamento = {},
        )
    }
}
