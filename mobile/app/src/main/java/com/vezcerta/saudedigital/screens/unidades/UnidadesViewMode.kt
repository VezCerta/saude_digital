package com.vezcerta.saudedigital.screens.unidades

import androidx.lifecycle.ViewModel

class UnidadesViewModel : ViewModel() {
    val dadosLocalizacao = listOf(
        "Cidade" to "Quixadá-CE",
        "Rua e Nº" to "Rua Epitácio Pessoa, 1111",
        "Bairro" to "Centro",
    )

    val ubsLat = -5.199216261062459
    val ubsLng = -39.29487487356034
}