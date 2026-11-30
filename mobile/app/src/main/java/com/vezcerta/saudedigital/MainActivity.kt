package com.vezcerta.saudedigital

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PermIdentity
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.ViewModelProvider
import com.vezcerta.saudedigital.components.BottomNavigationBar
import com.vezcerta.saudedigital.components.MainTopAppBar
import com.vezcerta.saudedigital.network.SessionManager
import com.vezcerta.saudedigital.screens.cadastro.CadastroConcluidoScreen
import com.vezcerta.saudedigital.screens.cadastro.CadastroScreen
import com.vezcerta.saudedigital.screens.cadastro.CadastroViewModel
import com.vezcerta.saudedigital.screens.fila.FilaScreen
import com.vezcerta.saudedigital.screens.fila.FilaViewModel
import com.vezcerta.saudedigital.screens.login.LoginScreen
import com.vezcerta.saudedigital.screens.login.LoginViewModel
import com.vezcerta.saudedigital.screens.perfil.PerfilScreen
import com.vezcerta.saudedigital.screens.perfil.PerfilViewModel
import com.vezcerta.saudedigital.screens.unidades.UnidadesScreen
import com.vezcerta.saudedigital.screens.unidades.UnidadesViewModel
import com.vezcerta.saudedigital.ui.theme.VezCertaTheme

val ThemeBlue = Color(0xFF0052A5)

enum class NavigationTab(
    val label: String, val icon: ImageVector
) {
    UNIDADES("Unidades", Icons.Default.LocationOn),
    FILA("Fila", Icons.AutoMirrored.Filled.Assignment),
    PERFIL("Perfil", Icons.Default.PermIdentity)
}

enum class Tela { LOGIN, CADASTRO, CADASTRO_CONCLUIDO, APP }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        SessionManager.init(applicationContext)

        val loginViewModel = ViewModelProvider(
            this,
            LoginViewModel.factory(),
        )[LoginViewModel::class.java]

        val cadastroViewModel = ViewModelProvider(
            this,
            CadastroViewModel.factory(),
        )[CadastroViewModel::class.java]

        val filaViewModel = ViewModelProvider(
            this,
            FilaViewModel.factory(),
        )[FilaViewModel::class.java]

        val unidadesViewModel = ViewModelProvider(
            this,
            UnidadesViewModel.factory(),
        )[UnidadesViewModel::class.java]

        val perfilViewModel = ViewModelProvider(
            this,
            PerfilViewModel.factory(),
        )[PerfilViewModel::class.java]

        enableEdgeToEdge()
        setContent {
            VezCertaTheme {
                var tela by rememberSaveable {
                    mutableStateOf(
                        if (SessionManager.estaAutenticado()) Tela.APP else Tela.LOGIN
                    )
                }

                when (tela) {
                    Tela.LOGIN -> LoginScreen(
                        viewModel = loginViewModel,
                        onLoginSucesso = { tela = Tela.APP },
                        onCadastrar = { tela = Tela.CADASTRO },
                        onEsqueceuSenha = {
                            // TODO: recuperação de senha
                        },
                    )

                    Tela.CADASTRO -> {
                        BackHandler { tela = Tela.LOGIN }
                        CadastroScreen(
                            viewModel = cadastroViewModel,
                            onCadastroConcluido = { tela = Tela.CADASTRO_CONCLUIDO },
                        )
                    }
                    Tela.CADASTRO_CONCLUIDO -> CadastroConcluidoScreen(
                        onEntrar = { tela = Tela.LOGIN }
                    )
                    Tela.APP -> {
                        var selectedTab by rememberSaveable { mutableStateOf(NavigationTab.FILA) }

                        Scaffold(
                            modifier = Modifier.fillMaxSize(),
                            topBar = { MainTopAppBar() },
                            bottomBar = {
                                BottomNavigationBar(
                                    selectedTab = selectedTab,
                                    onTabSelected = { newTab -> selectedTab = newTab },
                                )
                            }
                        ) { innerPadding ->
                            val contentModifier = Modifier.padding(innerPadding)
                            when (selectedTab) {
                                NavigationTab.FILA -> FilaScreen(
                                    viewModel = filaViewModel,
                                    modifier = contentModifier,
                                )
                                NavigationTab.UNIDADES -> UnidadesScreen(
                                    viewModel = unidadesViewModel,
                                    modifier = contentModifier,
                                )
                                NavigationTab.PERFIL -> PerfilScreen(
                                    viewModel = perfilViewModel,
                                    modifier = contentModifier,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}