package com.vezcerta.saudedigital.screens.login

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vezcerta.saudedigital.R
import com.vezcerta.saudedigital.ui.theme.ThemeBlue
import com.vezcerta.saudedigital.ui.theme.VezCertaTheme

@Composable
fun LoginScreen(
    viewModel: LoginViewModel,
    onLoginSucesso: () -> Unit,
    onCadastrar: () -> Unit,
    modifier: Modifier = Modifier,
    onEsqueceuSenha: () -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                LoginEvent.LoginRealizado -> onLoginSucesso()
            }
        }
    }

    LoginContent(
        uiState = uiState,
        onIdentificadorChange = viewModel::onIdentificadorChange,
        onSenhaChange = viewModel::onSenhaChange,
        onAlternarVisibilidadeSenha = viewModel::onAlternarVisibilidadeSenha,
        onEntrar = viewModel::entrar,
        onCadastrar = onCadastrar,
        onEsqueceuSenha = onEsqueceuSenha,
        modifier = modifier,
    )
}

@Composable
fun LoginContent(
    uiState: LoginUiState,
    onIdentificadorChange: (String) -> Unit,
    onSenhaChange: (String) -> Unit,
    onAlternarVisibilidadeSenha: () -> Unit,
    onEntrar: () -> Unit,
    onCadastrar: () -> Unit,
    onEsqueceuSenha: () -> Unit,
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
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "Seja bem-vindo!",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = "Acesse sua conta ou se cadastre\npara iniciar a acompanhar sua fila",
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(24.dp))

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
                        rotulo = "E-mail ou CPF",
                        valor = uiState.identificador,
                        onValorChange = onIdentificadorChange,
                        placeholder = "Insira seu e-mail ou CPF",
                        erro = uiState.erroIdentificador,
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
                        placeholder = "Insira sua senha",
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
                        keyboardActions = KeyboardActions(onDone = { onEntrar() }),
                    )

                    Text(
                        text = "Esqueceu sua senha?",
                        fontSize = 14.sp,
                        textDecoration = TextDecoration.Underline,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.clickable(
                            enabled = !uiState.carregando,
                            onClick = onEsqueceuSenha,
                        ),
                    )

                    BotaoAzul(
                        texto = "Entrar",
                        onClick = onEntrar,
                        enabled = !uiState.carregando,
                        carregando = uiState.carregando,
                    )
                    BotaoAzul(
                        texto = "Cadastrar",
                        onClick = onCadastrar,
                        enabled = !uiState.carregando,
                    )
                }
            }
        }
    }
}

@Composable
fun BannerLogo() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(ThemeBlue)
            .statusBarsPadding()
            .padding(vertical = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Image(
                painter = painterResource(id = R.drawable.icon_topbar),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(40.dp),
            )
            Text(
                text = "Saúde Digital",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 28.sp,
            )
        }
    }
}

@Composable
fun CampoComRotulo(
    rotulo: String,
    valor: String,
    onValorChange: (String) -> Unit,
    placeholder: String,
    erro: String?,
    keyboardOptions: KeyboardOptions,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    ocultarTexto: Boolean = false,
    trailingIcon: (@Composable () -> Unit)? = null,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = rotulo,
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurface,
        )
        OutlinedTextField(
            value = valor,
            onValueChange = onValorChange,
            modifier = Modifier.fillMaxWidth(),
            enabled = enabled,
            placeholder = { Text(placeholder) },
            singleLine = true,
            isError = erro != null,
            supportingText = if (erro != null) {
                { Text(erro) }
            } else {
                null
            },
            trailingIcon = trailingIcon,
            visualTransformation = if (ocultarTexto) {
                PasswordVisualTransformation()
            } else {
                VisualTransformation.None
            },
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            shape = RoundedCornerShape(8.dp),
        )
    }
}

@Composable
fun BotaoAzul(
    texto: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    carregando: Boolean = false,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
        shape = RoundedCornerShape(8.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = ThemeBlue,
            contentColor = Color.White,
        ),
    ) {
        if (carregando) {
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                color = Color.White,
                strokeWidth = 2.5.dp,
            )
        } else {
            Text(text = texto, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun LoginScreenPreview() {
    VezCertaTheme {
        LoginContent(
            uiState = LoginUiState(identificador = "paciente@exemplo.com"),
            onIdentificadorChange = {},
            onSenhaChange = {},
            onAlternarVisibilidadeSenha = {},
            onEntrar = {},
            onCadastrar = {},
            onEsqueceuSenha = {},
        )
    }
}
