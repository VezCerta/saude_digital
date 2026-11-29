package com.vezcerta.saudedigital.screens.unidades

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vezcerta.saudedigital.NavigationTab
import com.vezcerta.saudedigital.R
import com.vezcerta.saudedigital.components.BottomNavigationBar
import com.vezcerta.saudedigital.components.MainTopAppBar
import com.vezcerta.saudedigital.screens.unidades.componentes.InfoTable
import com.vezcerta.saudedigital.screens.unidades.componentes.OfflineMapCard
import com.vezcerta.saudedigital.ui.theme.VezCertaTheme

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
            UnidadesScreen(
                viewModel = UnidadesViewModel(),
                modifier = Modifier.padding(innerPadding),
            )
        }
    }
}
