package com.vezcerta.saudedigital.network

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class PacienteSessao(
    val id: Int,
    val nome: String,
    val cpf: String? = null,
    val dataNascimento: String? = null,
    val email: String? = null,
    val telefone: String? = null,
    val endereco: String? = null,
)

interface SessionStore {
    fun salvarSessao(token: String, paciente: PacienteSessao)
    fun tokenAtual(): String?
    fun estaAutenticado(): Boolean
    fun limparSessao()
}

object SessionManager : SessionStore {
    private const val PREFS_NAME = "saude_digital_session"
    private const val KEY_TOKEN = "access_token"
    private const val KEY_ID = "paciente_id"
    private const val KEY_NOME = "paciente_nome"
    private const val KEY_CPF = "paciente_cpf"
    private const val KEY_DATA_NASCIMENTO = "paciente_data_nascimento"
    private const val KEY_EMAIL = "paciente_email"
    private const val KEY_TELEFONE = "paciente_telefone"
    private const val KEY_ENDERECO = "paciente_endereco"

    private var prefs: SharedPreferences? = null

    private val _accessToken = MutableStateFlow<String?>(null)
    val accessToken: StateFlow<String?> = _accessToken.asStateFlow()

    private val _paciente = MutableStateFlow<PacienteSessao?>(null)
    val paciente: StateFlow<PacienteSessao?> = _paciente.asStateFlow()

    fun init(context: Context) {
        val sharedPrefs = context.applicationContext.getSharedPreferences(
            PREFS_NAME,
            Context.MODE_PRIVATE,
        )
        prefs = sharedPrefs

        val tokenSalvo = sharedPrefs.getString(KEY_TOKEN, null)
        _accessToken.value = tokenSalvo

        val idSalvo = sharedPrefs.getInt(KEY_ID, -1)
        val nomeSalvo = sharedPrefs.getString(KEY_NOME, null)
        _paciente.value = if (!tokenSalvo.isNullOrBlank() && idSalvo > 0 && nomeSalvo != null) {
            PacienteSessao(
                id = idSalvo,
                nome = nomeSalvo,
                cpf = sharedPrefs.getString(KEY_CPF, null),
                dataNascimento = sharedPrefs.getString(KEY_DATA_NASCIMENTO, null),
                email = sharedPrefs.getString(KEY_EMAIL, null),
                telefone = sharedPrefs.getString(KEY_TELEFONE, null),
                endereco = sharedPrefs.getString(KEY_ENDERECO, null),
            )
        } else {
            null
        }
    }

    override fun salvarSessao(token: String, paciente: PacienteSessao) {
        _accessToken.value = token
        _paciente.value = paciente

        prefs?.edit()?.apply {
            putString(KEY_TOKEN, token)
            putInt(KEY_ID, paciente.id)
            putString(KEY_NOME, paciente.nome)
            putString(KEY_CPF, paciente.cpf)
            putString(KEY_DATA_NASCIMENTO, paciente.dataNascimento)
            putString(KEY_EMAIL, paciente.email)
            putString(KEY_TELEFONE, paciente.telefone)
            putString(KEY_ENDERECO, paciente.endereco)
            apply()
        }
    }

    override fun tokenAtual(): String? = _accessToken.value

    override fun estaAutenticado(): Boolean = !_accessToken.value.isNullOrBlank()

    override fun limparSessao() {
        _accessToken.value = null
        _paciente.value = null
        prefs?.edit()?.clear()?.apply()
    }
}
