package com.vezcerta.saudedigital.screens.cadastro

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vezcerta.saudedigital.screens.login.BannerLogo
import com.vezcerta.saudedigital.screens.login.BotaoAzul
import com.vezcerta.saudedigital.screens.login.CampoComRotulo
import com.vezcerta.saudedigital.ui.theme.VezCertaTheme

@Composable
fun CadastroScreen(
    viewModel: CadastroViewModel,
    onCadastroConcluido: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                CadastroEvent.CadastroRealizado -> onCadastroConcluido()
            }
        }
    }

    CadastroContent(
        uiState = uiState,
        onNomeChange = viewModel::onNomeChange,
        onCpfChange = viewModel::onCpfChange,
        onCartaoSusChange = viewModel::onCartaoSusChange,
        onEmailChange = viewModel::onEmailChange,
        onSenhaChange = viewModel::onSenhaChange,
        onAlternarVisibilidadeSenha = viewModel::onAlternarVisibilidadeSenha,
        onEfetuarCadastro = viewModel::efetuarCadastro,
        modifier = modifier,
    )
}

@Composable
fun CadastroContent(
    uiState: CadastroUiState,
    onNomeChange: (String) -> Unit,
    onCpfChange: (String) -> Unit,
    onCartaoSusChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onSenhaChange: (String) -> Unit,
    onAlternarVisibilidadeSenha: () -> Unit,
    onEfetuarCadastro: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
            .verticalScroll(rememberScrollState()),
    ) {
        BannerLogo()

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 32.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    if (uiState.erroGeral != null) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                        ) {
                            Text(
                                text = uiState.erroGeral,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    }

                    CampoComRotulo(
                        rotulo = "Nome Completo:",
                        valor = uiState.nome,
                        onValorChange = onNomeChange,
                        placeholder = "Insira o seu nome completo",
                        erro = uiState.erroNome,
                        enabled = !uiState.carregando,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Text,
                            imeAction = ImeAction.Next,
                        ),
                    )
                    CampoComRotulo(
                        rotulo = "CPF:",
                        valor = uiState.cpf,
                        onValorChange = onCpfChange,
                        placeholder = "00000000000",
                        erro = uiState.erroCpf,
                        enabled = !uiState.carregando,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Next,
                        ),
                    )
                    CampoComRotulo(
                        rotulo = "Cartão SUS:",
                        valor = uiState.cartaoSus,
                        onValorChange = onCartaoSusChange,
                        placeholder = "000000000000000",
                        erro = uiState.erroSus,
                        enabled = !uiState.carregando,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Next,
                        ),
                    )
                    CampoComRotulo(
                        rotulo = "Email:",
                        valor = uiState.email,
                        onValorChange = onEmailChange,
                        placeholder = "exemplo@gmail.com",
                        erro = uiState.erroEmail,
                        enabled = !uiState.carregando,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Next,
                        ),
                    )
                    CampoComRotulo(
                        rotulo = "Senha:",
                        valor = uiState.senha,
                        onValorChange = onSenhaChange,
                        placeholder = "Insira a sua senha",
                        erro = uiState.erroSenha,
                        enabled = !uiState.carregando,
                        ocultarTexto = !uiState.senhaVisivel,
                        trailingIcon = {
                            IconButton(
                                onClick = onAlternarVisibilidadeSenha,
                                enabled = !uiState.carregando,
                            ) {
                                Icon(
                                    imageVector = if (uiState.senhaVisivel) {
                                        Icons.Filled.VisibilityOff
                                    } else {
                                        Icons.Filled.Visibility
                                    },
                                    contentDescription = if (uiState.senhaVisivel) {
                                        "Ocultar senha"
                                    } else {
                                        "Mostrar senha"
                                    },
                                )
                            }
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done,
                        ),
                        keyboardActions = KeyboardActions(onDone = { onEfetuarCadastro() }),
                    )
                }
            }

            BotaoAzul(
                texto = "Efetuar Cadastro",
                onClick = onEfetuarCadastro,
                enabled = !uiState.carregando,
                carregando = uiState.carregando,
            )
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun CadastroScreenPreview() {
    VezCertaTheme {
        CadastroContent(
            uiState = CadastroUiState(nome = "Maria da Silva"),
            onNomeChange = {},
            onCpfChange = {},
            onCartaoSusChange = {},
            onEmailChange = {},
            onSenhaChange = {},
            onAlternarVisibilidadeSenha = {},
            onEfetuarCadastro = {},
        )
    }
}
