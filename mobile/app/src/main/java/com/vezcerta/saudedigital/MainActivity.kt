package com.vezcerta.saudedigital

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PermIdentity
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vezcerta.saudedigital.components.AppDrawerContent
import com.vezcerta.saudedigital.components.BottomNavigationBar
import com.vezcerta.saudedigital.components.ConfiguracoesDialog
import com.vezcerta.saudedigital.components.ConfirmarSaidaDialog
import com.vezcerta.saudedigital.components.EsqueceuSenhaDialog
import com.vezcerta.saudedigital.components.MainTopAppBar
import com.vezcerta.saudedigital.components.SobreAplicativoDialog
import com.vezcerta.saudedigital.network.SessionManager
import com.vezcerta.saudedigital.screens.cadastro.CadastroConcluidoScreen
import com.vezcerta.saudedigital.screens.cadastro.CadastroScreen
import com.vezcerta.saudedigital.screens.cadastro.CadastroViewModel
import com.vezcerta.saudedigital.screens.changeposition.ChangePositionScreen
import com.vezcerta.saudedigital.screens.changeposition.ChangePositionViewModel
import com.vezcerta.saudedigital.screens.fila.FilaScreen
import com.vezcerta.saudedigital.screens.fila.FilaViewModel
import com.vezcerta.saudedigital.screens.historico.HistoricoScreen
import com.vezcerta.saudedigital.screens.historico.HistoricoViewModel
import com.vezcerta.saudedigital.screens.login.LoginScreen
import com.vezcerta.saudedigital.screens.login.LoginViewModel
import com.vezcerta.saudedigital.screens.perfil.PerfilScreen
import com.vezcerta.saudedigital.screens.perfil.PerfilViewModel
import com.vezcerta.saudedigital.screens.unidades.UnidadesScreen
import com.vezcerta.saudedigital.screens.unidades.UnidadesViewModel
import com.vezcerta.saudedigital.ui.theme.ThemeWarningBackground
import com.vezcerta.saudedigital.ui.theme.VezCertaTheme
import kotlinx.coroutines.launch

enum class NavigationTab(
    val label: String, val icon: ImageVector
) {
    UNIDADES("Unidades", Icons.Default.LocationOn),
    FILA("Fila", Icons.AutoMirrored.Filled.Assignment),
    PERFIL("Perfil", Icons.Default.PermIdentity)
}

enum class Tela { LOGIN, CADASTRO, CADASTRO_CONCLUIDO, APP, MUDANCA_POSICAO }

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

        val historicoViewModel = ViewModelProvider(
            this,
            HistoricoViewModel.factory(),
        )[HistoricoViewModel::class.java]

        val changePositionViewModel = ViewModelProvider(
            this,
            ChangePositionViewModel.factory(),
        )[ChangePositionViewModel::class.java]

        enableEdgeToEdge()
        setContent {
            VezCertaTheme {
                val accessToken by SessionManager.accessToken.collectAsStateWithLifecycle()
                val pacienteSessao by SessionManager.paciente.collectAsStateWithLifecycle()

                var tela by rememberSaveable {
                    mutableStateOf(
                        if (SessionManager.estaAutenticado()) Tela.APP else Tela.LOGIN
                    )
                }
                var selectedTab by rememberSaveable { mutableStateOf(NavigationTab.FILA) }
                var exibirHistorico by rememberSaveable { mutableStateOf(false) }

                var mostrarEsqueceuSenha by rememberSaveable { mutableStateOf(false) }
                var mostrarSobre by rememberSaveable { mutableStateOf(false) }
                var mostrarConfiguracoes by rememberSaveable { mutableStateOf(false) }
                var mostrarConfirmarSaida by rememberSaveable { mutableStateOf(false) }

                LaunchedEffect(accessToken) {
                    if (accessToken.isNullOrBlank() && (tela == Tela.APP || tela == Tela.MUDANCA_POSICAO)) {
                        exibirHistorico = false
                        selectedTab = NavigationTab.FILA
                        tela = Tela.LOGIN
                    }
                }

                when (tela) {
                    Tela.LOGIN -> LoginScreen(
                        viewModel = loginViewModel,
                        onLoginSucesso = {
                            filaViewModel.carregarAbas()
                            perfilViewModel.recarregar()
                            historicoViewModel.recarregar()
                            exibirHistorico = false
                            selectedTab = NavigationTab.FILA
                            tela = Tela.APP
                        },
                        onCadastrar = { tela = Tela.CADASTRO },
                        onEsqueceuSenha = { mostrarEsqueceuSenha = true },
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

                    Tela.MUDANCA_POSICAO -> {
                        BackHandler {
                            selectedTab = NavigationTab.FILA
                            tela = Tela.APP
                        }
                        ChangePositionScreen(
                            viewModel = changePositionViewModel,
                            onAcompanharFila = {
                                selectedTab = NavigationTab.FILA
                                tela = Tela.APP
                            },
                            modifier = Modifier
                                .fillMaxSize()
                                .background(ThemeWarningBackground)
                                .statusBarsPadding()
                                .navigationBarsPadding(),
                        )
                    }

                    Tela.APP -> {
                        val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
                        val scope = rememberCoroutineScope()

                        if (drawerState.isOpen) {
                            BackHandler {
                                scope.launch { drawerState.close() }
                            }
                        } else if (exibirHistorico) {
                            BackHandler { exibirHistorico = false }
                        }

                        ModalNavigationDrawer(
                            drawerState = drawerState,
                            gesturesEnabled = selectedTab != NavigationTab.UNIDADES || exibirHistorico,
                            drawerContent = {
                                AppDrawerContent(
                                    onClose = { scope.launch { drawerState.close() } },
                                    onSobreClick = {
                                        scope.launch { drawerState.close() }
                                        mostrarSobre = true
                                    },
                                    onConfiguracoesClick = {
                                        scope.launch { drawerState.close() }
                                        mostrarConfiguracoes = true
                                    },
                                    onSairClick = {
                                        scope.launch { drawerState.close() }
                                        mostrarConfirmarSaida = true
                                    },
                                )
                            },
                        ) {
                            Scaffold(
                                modifier = Modifier.fillMaxSize(),
                                topBar = {
                                    MainTopAppBar(
                                        onMenuClick = { scope.launch { drawerState.open() } },
                                    )
                                },
                                bottomBar = {
                                    BottomNavigationBar(
                                        selectedTab = selectedTab,
                                        onTabSelected = { newTab ->
                                            exibirHistorico = false
                                            selectedTab = newTab
                                        },
                                    )
                                },
                            ) { innerPadding ->
                                val contentModifier = Modifier.padding(innerPadding)
                                if (exibirHistorico) {
                                    HistoricoScreen(
                                        viewModel = historicoViewModel,
                                        onVoltar = { exibirHistorico = false },
                                        modifier = contentModifier,
                                    )
                                } else {
                                    when (selectedTab) {
                                        NavigationTab.FILA -> FilaScreen(
                                            viewModel = filaViewModel,
                                            modifier = contentModifier,
                                            onIrParaConsultas = {
                                                selectedTab = NavigationTab.PERFIL
                                                historicoViewModel.recarregar()
                                                exibirHistorico = true
                                            },
                                            onPosicaoAlterada = { event ->
                                                changePositionViewModel.atualizarPosicao(
                                                    posicaoAnterior = event.posicaoAnterior,
                                                    novaPosicao = event.novaPosicao,
                                                    especialidade = event.especialidade,
                                                    medico = event.medico,
                                                    horarioAtualizacao = event.horarioAtualizacao,
                                                )
                                                tela = Tela.MUDANCA_POSICAO
                                            },
                                        )

                                        NavigationTab.UNIDADES -> UnidadesScreen(
                                            viewModel = unidadesViewModel,
                                            modifier = contentModifier,
                                        )

                                        NavigationTab.PERFIL -> PerfilScreen(
                                            viewModel = perfilViewModel,
                                            modifier = contentModifier,
                                            onHistoricoClick = {
                                                historicoViewModel.recarregar()
                                                exibirHistorico = true
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (mostrarEsqueceuSenha) {
                    EsqueceuSenhaDialog(onDismiss = { mostrarEsqueceuSenha = false })
                }
                if (mostrarSobre) {
                    SobreAplicativoDialog(onDismiss = { mostrarSobre = false })
                }
                if (mostrarConfiguracoes) {
                    ConfiguracoesDialog(
                        nomePaciente = pacienteSessao?.nome,
                        emailPaciente = pacienteSessao?.email,
                        onDismiss = { mostrarConfiguracoes = false },
                    )
                }
                if (mostrarConfirmarSaida) {
                    ConfirmarSaidaDialog(
                        onConfirmar = {
                            mostrarConfirmarSaida = false
                            SessionManager.limparSessao()
                        },
                        onDismiss = { mostrarConfirmarSaida = false },
                    )
                }
            }
        }
    }
}
