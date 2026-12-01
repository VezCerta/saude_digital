package com.vezcerta.saudedigital.screens.fila

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.vezcerta.saudedigital.network.ApiResult
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class FilaViewModel(
    private val repository: FilaRepository = FilaRepositoryImpl(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(FilaUiState())
    val uiState: StateFlow<FilaUiState> = _uiState.asStateFlow()

    private val _events = Channel<FilaEvent>(Channel.BUFFERED)
    val events: Flow<FilaEvent> = _events.receiveAsFlow()

    private val ultimasPosicoes = mutableMapOf<Int, Int>()

    private var carregarAbasJob: Job? = null
    private var mudarFilaJob: Job? = null
    private var pollingJob: Job? = null
    private var cancelamentoJob: Job? = null

    init {
        carregarAbas()
    }

    fun carregarAbas() {
        carregarAbasJob?.cancel()
        mudarFilaJob?.cancel()
        pollingJob?.cancel()
        carregarAbasJob = viewModelScope.launch {
            _uiState.update { it.copy(carregando = true, erro = null) }
            when (val result = repository.obterProfissionais()) {
                is ApiResult.Sucesso -> {
                    val profissionais = result.dados
                    if (profissionais.isEmpty()) {
                        _uiState.update {
                            it.copy(
                                profissionais = emptyList(),
                                selectedTabIndex = 0,
                                fila = emptyList(),
                                minhaPosicao = null,
                                aFrente = null,
                                estimativaMinutos = null,
                                carregando = false,
                                erro = null,
                            )
                        }
                        return@launch
                    }

                    val indiceAtual = _uiState.value.selectedTabIndex
                    val indiceValido = if (indiceAtual in profissionais.indices) indiceAtual else 0

                    _uiState.update {
                        it.copy(
                            profissionais = profissionais,
                            selectedTabIndex = indiceValido,
                            erro = null,
                        )
                    }
                    carregarFilaEEstimativa(
                        profissional = profissionais[indiceValido],
                        silencioso = false,
                    )
                }

                is ApiResult.Erro -> {
                    _uiState.update {
                        it.copy(
                            profissionais = emptyList(),
                            selectedTabIndex = 0,
                            fila = emptyList(),
                            minhaPosicao = null,
                            aFrente = null,
                            estimativaMinutos = null,
                            carregando = false,
                            erro = result.mensagem,
                        )
                    }
                }
            }
        }
    }

    fun mudarFila(index: Int) {
        val profissionais = _uiState.value.profissionais
        if (index !in profissionais.indices) return

        val profissional = profissionais[index]
        mudarFilaJob?.cancel()
        pollingJob?.cancel()
        mudarFilaJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    selectedTabIndex = index,
                    carregando = true,
                    erro = null,
                )
            }
            carregarFilaEEstimativa(
                profissional = profissional,
                silencioso = false,
            )
        }
    }

    fun atualizarSilenciosamente() {
        val profissional = _uiState.value.profissionalSelecionado ?: return
        if (carregarAbasJob?.isActive == true ||
            mudarFilaJob?.isActive == true ||
            pollingJob?.isActive == true
        ) {
            return
        }

        pollingJob = viewModelScope.launch {
            carregarFilaEEstimativa(
                profissional = profissional,
                silencioso = true,
            )
        }
    }

    fun abrirDialogCancelamento() {
        _uiState.update {
            it.copy(cancelamentoDialog = CancelamentoDialogState.Confirmacao)
        }
    }

    fun fecharDialogCancelamento() {
        cancelamentoJob?.cancel()
        cancelamentoJob = null
        _uiState.update {
            it.copy(cancelamentoDialog = CancelamentoDialogState.Oculto)
        }
    }

    fun confirmarCancelamento() {
        if (cancelamentoJob?.isActive == true) return
        val profissionalId = _uiState.value.profissionalSelecionado?.id

        cancelamentoJob = viewModelScope.launch {
            _uiState.update {
                it.copy(cancelamentoDialog = CancelamentoDialogState.Processando)
            }
            when (val result = repository.solicitarCancelamento(profissionalId)) {
                is ApiResult.Sucesso -> {
                    _uiState.update {
                        it.copy(cancelamentoDialog = CancelamentoDialogState.Confirmado)
                    }
                }

                is ApiResult.Erro -> {
                    _uiState.update {
                        it.copy(cancelamentoDialog = CancelamentoDialogState.Erro(result.mensagem))
                    }
                }
            }
        }
    }

    private suspend fun carregarFilaEEstimativa(
        profissional: ProfissionalFilaDto,
        silencioso: Boolean,
    ) = coroutineScope {
        val filaDeferred = async { repository.obterFila(profissional.id) }
        val estimativaDeferred = async { repository.obterEstimativa(profissional.id) }

        val filaResult = filaDeferred.await()
        val estimativaResult = estimativaDeferred.await()

        when (filaResult) {
            is ApiResult.Sucesso -> {
                val filaDados = filaResult.dados
                val estimativaDados = (estimativaResult as? ApiResult.Sucesso)?.dados
                val novaPosicao = filaDados.minhaPosicao ?: estimativaDados?.minhaPosicao

                if (novaPosicao != null) {
                    val anterior = ultimasPosicoes[profissional.id]
                    if (anterior != null && anterior != novaPosicao) {
                        _events.trySend(
                            FilaEvent.PosicaoAlterada(
                                posicaoAnterior = anterior,
                                novaPosicao = novaPosicao,
                                especialidade = profissional.cargo?.takeIf { it.isNotBlank() } ?: "Atendimento",
                                medico = profissional.nome,
                                horarioAtualizacao = horaAtualFormatada(),
                            )
                        )
                    }
                    ultimasPosicoes[profissional.id] = novaPosicao
                }

                _uiState.update {
                    it.copy(
                        fila = filaDados.fila,
                        minhaPosicao = novaPosicao,
                        aFrente = estimativaDados?.aFrente ?: novaPosicao?.let { pos -> (pos - 1).coerceAtLeast(0) },
                        estimativaMinutos = estimativaDados?.estimativaMinutos,
                        carregando = false,
                        erro = null,
                    )
                }
            }

            is ApiResult.Erro -> {
                if (!silencioso) {
                    _uiState.update {
                        it.copy(
                            fila = emptyList(),
                            minhaPosicao = null,
                            aFrente = null,
                            estimativaMinutos = null,
                            carregando = false,
                            erro = filaResult.mensagem,
                        )
                    }
                }
            }
        }
    }

    private fun horaAtualFormatada(): String =
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())

    companion object {
        fun factory(
            repository: FilaRepository = FilaRepositoryImpl(),
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return FilaViewModel(repository) as T
            }
        }
    }
}
