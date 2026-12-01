package com.vezcerta.saudedigital.screens.fila

import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vezcerta.saudedigital.screens.fila.componente.FilaContent
import com.vezcerta.saudedigital.ui.theme.VezCertaTheme
import kotlinx.coroutines.delay

@Composable
fun FilaScreen(
    viewModel: FilaViewModel,
    modifier: Modifier = Modifier,
    onIrParaConsultas: () -> Unit = {},
    onPosicaoAlterada: (FilaEvent.PosicaoAlterada) -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is FilaEvent.PosicaoAlterada -> onPosicaoAlterada(event)
            }
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(15_000)
            viewModel.atualizarSilenciosamente()
        }
    }

    FilaContent(
        uiState = uiState,
        onSelecionarAba = viewModel::mudarFila,
        onSolicitarCancelamento = viewModel::abrirDialogCancelamento,
        onRecarregar = {
            if (uiState.profissionais.isEmpty()) {
                viewModel.carregarAbas()
            } else {
                viewModel.mudarFila(uiState.selectedTabIndex)
            }
        },
        onFecharDialogCancelamento = viewModel::fecharDialogCancelamento,
        onConfirmarCancelamento = viewModel::confirmarCancelamento,
        onIrParaConsultas = onIrParaConsultas,
        modifier = modifier.background(MaterialTheme.colorScheme.background),
    )
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun FilaScreenPreview() {
    VezCertaTheme {
        FilaContent(
            uiState = FilaUiState(
                profissionais = listOf(
                    ProfissionalFilaDto(id = 1, nome = "Dr. João Silva", cargo = "Clínico Geral"),
                    ProfissionalFilaDto(id = 2, nome = "Dra. Maria Souza", cargo = "Enfermeira"),
                ),
                selectedTabIndex = 0,
                fila = listOf(
                    PacienteFila(posicao = 1, nome = "Ana Paula", voce = false),
                    PacienteFila(posicao = 2, nome = "Carlos Eduardo", voce = true),
                    PacienteFila(posicao = 3, nome = "Mariana Lima", voce = false),
                ),
                minhaPosicao = 2,
                aFrente = 1,
                estimativaMinutos = 15,
            ),
            onSelecionarAba = {},
            onSolicitarCancelamento = {},
            onRecarregar = {},
        )
    }
}
