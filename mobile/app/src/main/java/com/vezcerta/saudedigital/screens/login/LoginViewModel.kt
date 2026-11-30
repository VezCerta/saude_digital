package com.vezcerta.saudedigital.screens.login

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

class LoginViewModel(
    private val repository: LoginRepository = LoginRepositoryImpl(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    private val _events = Channel<LoginEvent>(Channel.BUFFERED)
    val events: Flow<LoginEvent> = _events.receiveAsFlow()

    fun onIdentificadorChange(valor: String) {
        _uiState.update {
            it.copy(
                identificador = valor,
                erroIdentificador = null,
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

    fun entrar() {
        val estadoAtual = _uiState.value
        if (estadoAtual.carregando) return

        val identificadorLimpo = estadoAtual.identificador.trim()
        val erroIdentificador = validarIdentificador(identificadorLimpo)
        val erroSenha = validarSenha(estadoAtual.senha)

        if (erroIdentificador != null || erroSenha != null) {
            _uiState.update {
                it.copy(
                    erroIdentificador = erroIdentificador,
                    erroSenha = erroSenha,
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(carregando = true, erroGeral = null) }

            when (val resultado = repository.entrar(identificadorLimpo, estadoAtual.senha)) {
                is LoginResult.Sucesso -> {
                    _uiState.update { it.copy(carregando = false, senha = "") }
                    _events.send(LoginEvent.LoginRealizado)
                }

                is LoginResult.Erro -> {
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

        internal fun validarIdentificador(valor: String): String? {
            val texto = valor.trim()
            if (texto.isEmpty()) return "Informe seu e-mail ou CPF."

            if (texto.contains("@")) {
                return if (EMAIL_REGEX.matches(texto)) null else "Digite um e-mail válido."
            }

            val apenasDigitos = texto.filter { it.isDigit() }
            return if (apenasDigitos.length == 11) {
                null
            } else {
                "Digite um e-mail ou CPF válido."
            }
        }

        internal fun validarSenha(senha: String): String? =
            if (senha.isEmpty()) "Informe sua senha." else null

        fun factory(
            repository: LoginRepository = LoginRepositoryImpl(),
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return LoginViewModel(repository) as T
            }
        }
    }
}
