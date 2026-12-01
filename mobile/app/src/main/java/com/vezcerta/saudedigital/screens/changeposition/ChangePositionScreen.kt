package com.vezcerta.saudedigital.screens.changeposition

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import com.vezcerta.saudedigital.ui.theme.ThemeWarning
import com.vezcerta.saudedigital.ui.theme.ThemeWarningBackground
import com.vezcerta.saudedigital.ui.theme.ThemeWarningBorder
import com.vezcerta.saudedigital.ui.theme.ThemeWarningCard
import com.vezcerta.saudedigital.ui.theme.ThemeWarningContainer
import com.vezcerta.saudedigital.ui.theme.ThemeWarningDarkText
import com.vezcerta.saudedigital.ui.theme.ThemeWarningLightText
import com.vezcerta.saudedigital.ui.theme.ThemeWarningText
import com.vezcerta.saudedigital.ui.theme.VezCertaTheme

@Composable
fun ChangePositionScreen(
    viewModel: ChangePositionViewModel,
    onAcompanharFila: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    ChangePositionContent(
        uiState = uiState,
        onAcompanharFila = onAcompanharFila,
        modifier = modifier,
    )
}

@Composable
fun ChangePositionContent(
    uiState: ChangePositionUiState,
    onAcompanharFila: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .background(ThemeWarningBackground)
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(ThemeWarningCard),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Autorenew,
                    contentDescription = null,
                    tint = ThemeWarning,
                    modifier = Modifier.size(24.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Sua posição na fila mudou",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = ThemeWarningDarkText,
                    lineHeight = 24.sp
                )
                Text(
                    text = "Sua posição na fila mudou um pouco, mas ficamos aqui para acompanhar junto com você.",
                    fontSize = 13.sp,
                    color = ThemeWarningText,
                    lineHeight = 18.sp
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.7f)
                .clip(RoundedCornerShape(20.dp))
                .background(ThemeWarningContainer)
                .padding(vertical = 24.dp, horizontal = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier.fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ThemeWarningLightText,
                    border = BorderStroke(1.dp, ThemeWarningBorder),
                    modifier = Modifier
                        .fillMaxWidth(0.3f)
                        .aspectRatio(1f)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "POSIÇÃO ANTERIOR",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = ThemeWarningText,
                            letterSpacing = 0.5.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = uiState.posicaoAnterior.toString(),
                            fontSize = 38.sp,
                            fontWeight = FontWeight.Bold,
                            color = ThemeWarning
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(ThemeWarning),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.ArrowDownward,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ThemeWarningLightText,
                    border = BorderStroke(2.dp, ThemeWarning),
                    modifier = Modifier
                        .fillMaxWidth(0.4f)
                        .aspectRatio(1f)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "NOVA POSIÇÃO",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = ThemeWarningText,
                            letterSpacing = 0.5.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = uiState.novaPosicao.toString(),
                            fontSize = 42.sp,
                            fontWeight = FontWeight.Bold,
                            color = ThemeWarning
                        )
                    }
                }
            }
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(ThemeWarningCard),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.MedicalServices,
                        contentDescription = null,
                        tint = ThemeWarningText,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column {
                    Text(
                        text = uiState.especialidade,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = ThemeWarningDarkText
                    )
                    Text(
                        text = uiState.medico,
                        fontSize = 13.sp,
                        color = ThemeWarningText
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.AccessTime,
                    contentDescription = null,
                    tint = ThemeWarningText,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Atualizado às ${uiState.horarioAtualizacao}",
                    fontSize = 13.sp,
                    color = ThemeWarningText
                )
            }
        }

        // Action Button
        Button(
            onClick = onAcompanharFila,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = ThemeWarning,
                contentColor = Color.White
            )
        ) {
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Acompanhar fila",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Text(
            text = "Não se preocupe: continuaremos acompanhando sua posição e avisaremos sobre novas atualizações.",
            fontSize = 12.sp,
            color = ThemeWarningText,
            textAlign = TextAlign.Center,
            lineHeight = 18.sp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp)
        )
    }
}

@Preview(showBackground = true, widthDp = 393, heightDp = 800)
@Composable
private fun ChangePositionScreenPreview() {
    VezCertaTheme {
        ChangePositionContent(
            uiState = ChangePositionUiState(
                posicaoAnterior = 5,
                novaPosicao = 8,
                especialidade = "Consulta de Clínica Geral",
                medico = "Dra. Marina Costa",
                horarioAtualizacao = "14:32",
            ),
            onAcompanharFila = {},
        )
    }
}
