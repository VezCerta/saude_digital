package com.vezcerta.saudedigital.screens.perfil

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vezcerta.saudedigital.ThemeBlue
import com.vezcerta.saudedigital.ui.theme.VezCertaTheme

@Composable
fun PerfilScreen(
    viewModel: PerfilViewModel,
    modifier: Modifier = Modifier,
    onHistoricoClick: () -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    PerfilContent(
        uiState = uiState,
        onHistoricoClick = onHistoricoClick,
        onRecarregar = viewModel::recarregar,
        modifier = modifier,
    )
}

@Composable
fun PerfilContent(
    uiState: PerfilUiState,
    onHistoricoClick: () -> Unit,
    onRecarregar: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(PerfilCores.Fundo)
    ) {
        when (uiState) {
            PerfilUiState.Loading -> CircularProgressIndicator(
                modifier = Modifier.align(Alignment.Center),
                color = ThemeBlue,
            )

            is PerfilUiState.Error -> Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    text = uiState.errorMessage,
                    color = PerfilCores.TextoSecundario,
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

            is PerfilUiState.Success -> PerfilConteudo(
                paciente = uiState.paciente,
                onHistoricoClick = onHistoricoClick,
            )
        }
    }
}

@Composable
private fun PerfilConteudo(
    paciente: Paciente,
    onHistoricoClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
    ) {
        Text(
            text = "Meu perfil",
            color = PerfilCores.TextoPrincipal,
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
        )
        Spacer(modifier = Modifier.height(16.dp))

        PerfilHeader(
            paciente = paciente,
            onHistoricoClick = onHistoricoClick,
        )
        Spacer(modifier = Modifier.height(24.dp))

        CartaoDadosPessoais(paciente = paciente)
        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "Mantenha seus dados atualizados para facilitar seu atendimento.",
            color = PerfilCores.TextoSecundario,
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
        )
    }
}

@Preview(showBackground = true, widthDp = 393, heightDp = 700)
@Composable
private fun PerfilScreenPreview() {
    VezCertaTheme {
        PerfilContent(
            uiState = PerfilUiState.Success(PacienteExemplo),
            onHistoricoClick = {},
        )
    }
}
