package com.vezcerta.saudedigital.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vezcerta.saudedigital.ui.theme.ThemeBlue
import com.vezcerta.saudedigital.ui.theme.ThemeDivider
import com.vezcerta.saudedigital.ui.theme.ThemeError
import com.vezcerta.saudedigital.ui.theme.ThemeSurface
import com.vezcerta.saudedigital.ui.theme.ThemeTextPrimary
import com.vezcerta.saudedigital.ui.theme.ThemeTextSecondary

/**
 * Diálogo informativo sobre o aplicativo Saúde Digital (VezCerta).
 */
@Composable
fun SobreAplicativoDialog(onDismiss: () -> Unit) {
    InformationalDialog(
        title = "Sobre o aplicativo",
        buttonLabel = "Fechar",
        onDismiss = onDismiss,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Saúde Digital (VezCerta)",
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = ThemeTextPrimary,
            )
            Text(
                text = "Aplicativo para acompanhamento em tempo real das filas de atendimento da UBS Rosália Mota Almeida — Quixeramobim-CE.",
                fontSize = 14.sp,
                color = ThemeTextSecondary,
            )
            Text(
                text = "Versão 1.0",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = ThemeTextSecondary,
            )
        }
    }
}

/**
 * Diálogo de configurações exibindo a conta conectada e o comportamento de atualização da fila.
 */
@Composable
fun ConfiguracoesDialog(
    nomePaciente: String?,
    emailPaciente: String?,
    onDismiss: () -> Unit,
) {
    val nome = nomePaciente?.takeIf { it.isNotBlank() }
    val email = emailPaciente?.takeIf { it.isNotBlank() }

    InformationalDialog(
        title = "Configurações",
        buttonLabel = "Fechar",
        onDismiss = onDismiss,
    ) {
        Column {
            Text(
                text = "Conta conectada",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = ThemeTextPrimary,
            )
            Spacer(modifier = Modifier.height(4.dp))
            if (nome == null && email == null) {
                Text(
                    text = "Dados do paciente não disponíveis no momento.",
                    fontSize = 14.sp,
                    color = ThemeTextSecondary,
                )
            } else {
                if (nome != null) {
                    Text(
                        text = nome,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = ThemeTextPrimary,
                    )
                }
                if (email != null) {
                    Text(
                        text = email,
                        fontSize = 13.sp,
                        color = ThemeTextSecondary,
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = ThemeDivider)
            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Atualização da fila",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = ThemeTextPrimary,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "A posição na fila é atualizada automaticamente de forma periódica a cada 15 segundos enquanto você estiver conectado.",
                fontSize = 14.sp,
                color = ThemeTextSecondary,
            )
        }
    }
}

/**
 * Diálogo orientando o paciente sobre a redefinição de senha na recepção da UBS.
 */
@Composable
fun EsqueceuSenhaDialog(onDismiss: () -> Unit) {
    InformationalDialog(
        title = "Esqueceu sua senha?",
        buttonLabel = "Entendi",
        onDismiss = onDismiss,
    ) {
        Text(
            text = "Para redefinir sua senha de acesso, procure a recepção da UBS Rosália Mota Almeida informando seu CPF ou número do Cartão SUS para que um atendente realize a atualização.",
            fontSize = 14.sp,
            color = ThemeTextSecondary,
        )
    }
}

/**
 * Diálogo de confirmação para sair da conta do paciente.
 */
@Composable
fun ConfirmarSaidaDialog(
    onConfirmar: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ThemeSurface,
        title = {
            Text(
                text = "Sair da conta",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = ThemeTextPrimary,
            )
        },
        text = {
            Text(
                text = "Tem certeza de que deseja sair da sua conta?",
                fontSize = 14.sp,
                color = ThemeTextSecondary,
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = "Cancelar",
                    color = ThemeTextSecondary,
                    fontWeight = FontWeight.Medium,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirmar) {
                Text(
                    text = "Sair",
                    color = ThemeError,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        },
    )
}

@Composable
private fun InformationalDialog(
    title: String,
    buttonLabel: String,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ThemeSurface,
        title = {
            Text(
                text = title,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = ThemeTextPrimary,
            )
        },
        text = content,
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = buttonLabel,
                    color = ThemeBlue,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        },
    )
}
