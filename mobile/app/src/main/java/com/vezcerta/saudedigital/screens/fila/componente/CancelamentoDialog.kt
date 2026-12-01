package com.vezcerta.saudedigital.screens.fila.componente

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.vezcerta.saudedigital.screens.fila.CancelamentoDialogState
import com.vezcerta.saudedigital.ui.theme.ThemeBlue
import com.vezcerta.saudedigital.ui.theme.ThemeCardBorder
import com.vezcerta.saudedigital.ui.theme.ThemeError
import com.vezcerta.saudedigital.ui.theme.ThemeLightBlue
import com.vezcerta.saudedigital.ui.theme.ThemeSurface
import com.vezcerta.saudedigital.ui.theme.ThemeTextPrimary
import com.vezcerta.saudedigital.ui.theme.ThemeTextSecondary
import com.vezcerta.saudedigital.ui.theme.VezCertaTheme

@Composable
fun CancelamentoDialog(
    state: CancelamentoDialogState,
    onDismiss: () -> Unit,
    onConfirmar: () -> Unit,
    onIrParaConsultas: () -> Unit,
) {
    if (state == CancelamentoDialogState.Oculto) return

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = ThemeSurface,
            border = BorderStroke(1.dp, ThemeCardBorder),
            shadowElevation = 6.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                when (state) {
                    CancelamentoDialogState.Oculto -> Unit

                    CancelamentoDialogState.Confirmacao -> {
                        Icon(
                            imageVector = Icons.Filled.Warning,
                            contentDescription = null,
                            tint = ThemeError,
                            modifier = Modifier.size(64.dp),
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Quer mesmo desmarcar a consulta?",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = ThemeTextPrimary,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Essa ação não poderá ser desfeita!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ThemeTextSecondary,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Button(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ThemeBlue,
                                    contentColor = Color.White,
                                ),
                            ) {
                                Text(
                                    text = "Manter consulta",
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                )
                            }
                            Button(
                                onClick = onConfirmar,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ThemeError,
                                    contentColor = Color.White,
                                ),
                            ) {
                                Text(
                                    text = "Sim, desmarcar",
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                )
                            }
                        }
                    }

                    CancelamentoDialogState.Processando -> {
                        CircularProgressIndicator(
                            color = ThemeBlue,
                            trackColor = ThemeLightBlue,
                            strokeWidth = 5.dp,
                            modifier = Modifier.size(56.dp),
                        )
                        Spacer(modifier = Modifier.height(18.dp))
                        Text(
                            text = "Enviando solicitação para desmarcar",
                            style = MaterialTheme.typography.bodyLarge,
                            color = ThemeTextPrimary,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        Button(
                            onClick = onDismiss,
                            modifier = Modifier.height(44.dp),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 24.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ThemeBlue,
                                contentColor = Color.White,
                            ),
                        ) {
                            Text(
                                text = "Manter consulta",
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }

                    CancelamentoDialogState.Confirmado -> {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .background(ThemeBlue, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(36.dp),
                            )
                        }
                        Spacer(modifier = Modifier.height(18.dp))
                        Text(
                            text = "Solicitação enviada com sucesso!",
                            style = MaterialTheme.typography.bodyLarge,
                            color = ThemeTextPrimary,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        Button(
                            onClick = onIrParaConsultas,
                            modifier = Modifier.height(44.dp),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 24.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ThemeBlue,
                                contentColor = Color.White,
                            ),
                        ) {
                            Text(
                                text = "Ir para consultas",
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }

                    is CancelamentoDialogState.Erro -> {
                        Icon(
                            imageVector = Icons.Default.ErrorOutline,
                            contentDescription = null,
                            tint = ThemeError,
                            modifier = Modifier.size(52.dp),
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = state.mensagem,
                            style = MaterialTheme.typography.bodyMedium,
                            color = ThemeTextPrimary,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        Button(
                            onClick = onDismiss,
                            modifier = Modifier.height(44.dp),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 28.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ThemeBlue,
                                contentColor = Color.White,
                            ),
                        ) {
                            Text(
                                text = "Fechar",
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun CancelamentoDialogConfirmacaoPreview() {
    VezCertaTheme {
        CancelamentoDialog(
            state = CancelamentoDialogState.Confirmacao,
            onDismiss = {},
            onConfirmar = {},
            onIrParaConsultas = {},
        )
    }
}
