package com.vezcerta.saudedigital.screens.fila

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

class FilaViewModel(
    private val repository: FilaRepository = FilaRepositoryImpl(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(FilaUiState())
    val uiState: StateFlow<FilaUiState> = _uiState.asStateFlow()

    private var carregarAbasJob: Job? = null
    private var mudarFilaJob: Job? = null

    init {
        carregarAbas()
    }

    fun carregarAbas() {
        carregarAbasJob?.cancel()
        mudarFilaJob?.cancel()
        carregarAbasJob = viewModelScope.launch {
            _uiState.update { it.copy(carregando = true, erro = null) }
            try {
                val profissionais = repository.obterProfissionais()
                if (profissionais.isEmpty()) {
                    _uiState.update {
                        it.copy(
                            abas = emptyMap(),
                            selectedTabIndex = 0,
                            fila = emptyList(),
                            carregando = false,
                            erro = null,
                        )
                    }
                    return@launch
                }

                _uiState.update {
                    it.copy(
                        abas = profissionais,
                        selectedTabIndex = 0,
                        erro = null,
                    )
                }
                carregarFila(chave = profissionais.keys.first())
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        abas = emptyMap(),
                        selectedTabIndex = 0,
                        fila = emptyList(),
                        carregando = false,
                        erro = "Não foi possível carregar as filas. Tente novamente.",
                    )
                }
            }
        }
    }

    fun mudarFila(index: Int) {
        val keys = _uiState.value.abas.keys.toList()
        if (index !in keys.indices) return

        val key = keys[index]
        mudarFilaJob?.cancel()
        mudarFilaJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    selectedTabIndex = index,
                    carregando = true,
                    erro = null,
                )
            }
            carregarFila(chave = key)
        }
    }

    private suspend fun carregarFila(chave: String) {
        try {
            val filaAtualizada = repository.obterFila(chave)
            _uiState.update {
                it.copy(
                    fila = filaAtualizada,
                    carregando = false,
                    erro = null,
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            _uiState.update {
                it.copy(
                    fila = emptyList(),
                    carregando = false,
                    erro = "Não foi possível carregar a fila. Tente novamente.",
                )
            }
        }
    }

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
