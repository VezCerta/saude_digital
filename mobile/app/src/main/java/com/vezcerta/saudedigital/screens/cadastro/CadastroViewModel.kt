package com.vezcerta.saudedigital.screens.cadastro

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class CadastroViewModel(
    private val repository: CadastroRepository = CadastroRepositoryImpl(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(CadastroUiState())
    val uiState: StateFlow<CadastroUiState> = _uiState.asStateFlow()

    private val _events = Channel<CadastroEvent>(Channel.BUFFERED)
    val events: Flow<CadastroEvent> = _events.receiveAsFlow()

    fun onNomeChange(valor: String) {
        _uiState.update {
            it.copy(
                nome = valor,
                erroNome = null,
                erroGeral = null,
            )
        }
    }

    fun onCpfChange(valor: String) {
        _uiState.update {
            it.copy(
                cpf = valor.filter(Char::isDigit).take(11),
                erroCpf = null,
                erroGeral = null,
            )
        }
    }

    fun onCartaoSusChange(valor: String) {
        _uiState.update {
            it.copy(
                cartaoSus = valor.filter(Char::isDigit).take(15),
                erroSus = null,
                erroGeral = null,
            )
        }
    }

    fun onEmailChange(valor: String) {
        _uiState.update {
            it.copy(
                email = valor,
                erroEmail = null,
                erroGeral = null,
            )
        }
    }

    fun onSenhaChange(valor: String) {
        _uiState.update {
            it.copy(
                senha = valor,
                erroSenha = null,
                erroGeral = null,
            )
        }
    }

    fun onAlternarVisibilidadeSenha() {
        _uiState.update { it.copy(senhaVisivel = !it.senhaVisivel) }
    }

    fun limparFormulario() {
        _uiState.value = CadastroUiState()
    }

    fun efetuarCadastro() {
        val estadoAtual = _uiState.value
        if (estadoAtual.carregando) return

        val nomeLimpo = estadoAtual.nome.trim()
        val emailLimpo = estadoAtual.email.trim()

        val erroNome = validarNome(nomeLimpo)
        val erroCpf = validarCpf(estadoAtual.cpf)
        val erroSus = validarCartaoSus(estadoAtual.cartaoSus)
        val erroEmail = validarEmail(emailLimpo)
        val erroSenha = validarSenha(estadoAtual.senha)

        if (listOf(erroNome, erroCpf, erroSus, erroEmail, erroSenha).any { it != null }) {
            _uiState.update {
                it.copy(
                    erroNome = erroNome,
                    erroCpf = erroCpf,
                    erroSus = erroSus,
                    erroEmail = erroEmail,
                    erroSenha = erroSenha,
                )
            }
            return
        }

        val dados = CadastroDados(
            nome = nomeLimpo,
            cpf = estadoAtual.cpf,
            cartaoSus = estadoAtual.cartaoSus,
            email = emailLimpo,
            senha = estadoAtual.senha,
        )

        viewModelScope.launch {
            _uiState.update { it.copy(carregando = true, erroGeral = null) }

            when (val resultado = repository.cadastrar(dados)) {
                is CadastroResult.Sucesso -> {
                    limparFormulario()
                    _events.send(CadastroEvent.CadastroRealizado)
                }

                is CadastroResult.Erro -> {
                    _uiState.update {
                        it.copy(
                            carregando = false,
                            erroGeral = resultado.mensagem,
                        )
                    }
                }
            }
        }
    }

    companion object {
        private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

        internal fun validarNome(nome: String): String? =
            if (nome.isBlank()) "Informe seu nome completo." else null

        internal fun validarCpf(cpf: String): String? =
            if (cpf.length != 11 || !cpf.all(Char::isDigit)) "O CPF tem 11 dígitos." else null

        internal fun validarCartaoSus(cartaoSus: String): String? =
            if (cartaoSus.length != 15 || !cartaoSus.all(Char::isDigit)) {
                "O Cartão SUS tem 15 dígitos."
            } else {
                null
            }

        internal fun validarEmail(email: String): String? {
            val texto = email.trim()
            return when {
                texto.isEmpty() -> "Informe seu e-mail."
                !EMAIL_REGEX.matches(texto) -> "Digite um e-mail válido."
                else -> null
            }
        }

        internal fun validarSenha(senha: String): String? =
            if (senha.length < 6) "A senha deve ter ao menos 6 caracteres." else null

        fun factory(
            repository: CadastroRepository = CadastroRepositoryImpl(),
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return CadastroViewModel(repository) as T
            }
        }
    }
}
