package com.vezcerta.saudedigital.screens.unidades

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vezcerta.saudedigital.NavigationTab
import com.vezcerta.saudedigital.R
import com.vezcerta.saudedigital.ui.theme.ThemeBlue
import com.vezcerta.saudedigital.components.BottomNavigationBar
import com.vezcerta.saudedigital.components.MainTopAppBar
import com.vezcerta.saudedigital.screens.unidades.componentes.InfoTable
import com.vezcerta.saudedigital.screens.unidades.componentes.OfflineMapCard
import com.vezcerta.saudedigital.ui.theme.VezCertaTheme

@Composable
fun UnidadesScreen(
    viewModel: UnidadesViewModel,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    UnidadesContent(
        uiState = uiState,
        onRecarregar = viewModel::recarregar,
        modifier = modifier,
    )
}

@Composable
fun UnidadesContent(
    uiState: UnidadesUiState,
    onRecarregar: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    when (uiState) {
        is UnidadesUiState.Loading -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(Color(0xFFF8FAFC)),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = ThemeBlue)
            }
        }

        is UnidadesUiState.Error -> {
            Column(
                modifier = modifier
                    .fillMaxSize()
                    .background(Color(0xFFF8FAFC))
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = uiState.mensagem,
                    fontSize = 16.sp,
                    color = Color(0xFF0F172A),
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(16.dp))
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
                        fontSize = 14.sp,
                    )
                }
            }
        }

        is UnidadesUiState.Success -> {
            val unidade = uiState.unidade
            val dadosLocalizacao = unidade.toInfoItems()

            Column(
                modifier = modifier
                    .fillMaxSize()
                    .background(Color(0xFFF8FAFC))
                    .padding(horizontal = 16.dp),
            ) {
                Text(
                    text = unidade.nome,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0F172A),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp, bottom = 20.dp),
                )

                OfflineMapCard(
                    latitude = unidade.latitude,
                    longitude = unidade.longitude,
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(top = 24.dp, bottom = 16.dp),
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.location),
                        contentDescription = "Localização",
                        tint = Color(0xFF0F172A),
                        modifier = Modifier.size(24.dp),
                    )
                    Text(
                        text = "Localização",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F172A),
                    )
                }

                InfoTable(
                    items = dadosLocalizacao,
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun UnidadesScreenPreview() {
    VezCertaTheme {
        Scaffold(
            topBar = { MainTopAppBar() },
            bottomBar = {
                BottomNavigationBar(
                    selectedTab = NavigationTab.UNIDADES,
                    onTabSelected = {},
                )
            },
        ) { innerPadding ->
            UnidadesContent(
                uiState = UnidadesUiState.Success(
                    UnidadeSaude(
                        nome = "UBS Centro",
                        cidade = "Quixadá-CE",
                        ruaENumero = "Rua Epitácio Pessoa, 1111",
                        bairro = "Centro",
                        latitude = -5.199216261062459,
                        longitude = -39.29487487356034,
                    )
                ),
                modifier = Modifier.padding(innerPadding),
            )
        }
    }
}
