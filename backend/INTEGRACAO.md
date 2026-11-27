# Guia de integração com o back-end

**API:** https://ubs-backend-90zn.onrender.com  |  **Documentação interativa:** `/docs`

> O plano gratuito do Render "dorme": a primeira chamada depois de um tempo parado pode levar uns 50 segundos. Antes de apresentar, abra `/docs` ou chame `GET /fila/profissionais` para acordar o servidor.

## Regras gerais

- Corpo e resposta em JSON (`Content-Type: application/json`).
- Todas as rotas, exceto o login do funcionário, o login do paciente e o cadastro do paciente (`POST /paciente/cadastro`), exigem o header `Authorization: Bearer <accessToken>`.
- Existem dois tipos de token, e um não funciona no lugar do outro:
  - **Funcionário (web):** `POST /auth/login`
  - **Paciente (app):** `POST /paciente/login`
- O token vale 8 horas. Token ausente, inválido ou do tipo errado responde `401`.
- Erros vêm no formato `{ "message": "...", "error": "...", "statusCode": 400 }`.
- CORS: o back aceita `localhost` em qualquer porta. Para outro endereço (site publicado), peça para incluir em `CORS_ORIGINS`. O app Android não depende de CORS.

## Web (funcionário)

| Tela | Rota | Resposta |
| --- | --- | --- |
| Login | `POST /auth/login` `{ "email", "senha" }` | `{ accessToken, usuario }` |
| Abas dos profissionais | `GET /fila/profissionais` | `[{ id, nome, cargo }]` |
| Fila | `GET /fila?profissionalId=2&busca=ana` (a busca ignora acentos) | `[{ id, senha, status, paciente, profissional, posicao, estimativaMinutos }]` |
| Remover paciente | `PATCH /fila/{id}/remover` | atendimento com `status: "CANCELADO"` |
| Colocar na fila | `POST /fila` `{ "pacienteId", "senha", "profissionalId" }` | atendimento criado |
| Consultas | `GET /consultas?profissionalId=1&data=2026-11-16` | `[{ id, status, horario, paciente: { nome, cpf }, profissional }]` |
| Cadastrar consulta | `POST /consultas` `{ "pacienteId", "profissionalId" }` | atendimento criado |
| Solicitações de saída | `GET /solicitacoes-saida?profissionalId=1` | `[{ id, status, horarioSolicitacao, atendimentoId, paciente: { nome, cpf }, profissional }]` |
| Bolinha do menu | `GET /solicitacoes-saida/total` | `{ total }` |
| Aceitar solicitação | `PATCH /solicitacoes-saida/{id}/aceitar` | `{ id, status: "ACEITA" }` |
| Buscar paciente | `GET /pacientes?busca=maria` (nome ou CPF) | `[{ id, nome, identificador, telefone, email, dataNascimento, endereco }]` |
| Cadastrar paciente | `POST /pacientes` `{ nome, identificador (CPF), telefone, email, dataNascimento, endereco, senha }` | paciente criado |
| Redefinir senha do paciente | `PATCH /pacientes/{id}/senha` `{ "novaSenha" }` | `{ mensagem }` |
| Meu perfil | `GET /auth/me` | perfil com CPF mascarado |
| Editar perfil | `PATCH /auth/me` `{ nome, email, telefone, nomeSocial }` | perfil atualizado |
| Trocar senha | `PATCH /auth/senha` `{ senhaAtual, novaSenha }` | `{ mensagem }` |

`status` do atendimento: `AGUARDANDO`, `EM_TRIAGEM`, `EM_ATENDIMENTO`, `FINALIZADO`, `CANCELADO`.

## App (paciente)

| Tela | Rota | Resposta |
| --- | --- | --- |
| Login (CPF ou e-mail) | `POST /paciente/login` `{ "login", "senha" }` | `{ accessToken, paciente }` |
| Abas dos profissionais | `GET /paciente/profissionais` | `[{ id, nome, cargo }]` |
| Fila ativa | `GET /paciente/fila?profissionalId=2` | `{ profissional, minhaPosicao, fila: [{ posicao, nome, voce }] }` |
| Meu perfil | `GET /paciente/me` | `{ nome, cpf (mascarado), dataNascimento, email, telefone, endereco }` |
| Histórico de consultas | `GET /paciente/consultas` | `{ total, consultas: [{ id, profissional, data, situacao }] }` |
| Solicitar cancelamento | `POST /paciente/cancelamento` `{ "profissionalId": 2 }` | `{ id, status: "PENDENTE", ... }` |

- A fila só devolve posição, nome e o destaque `voce` (dados pessoais dos outros pacientes não são enviados).
- Se o paciente está em mais de uma fila, o cancelamento exige o `profissionalId`.
- `situacao` do histórico: `Aguardando`, `Em triagem`, `Em atendimento`, `Atendido`, `Desistiu`. A tela mostra só `Atendido` e `Desistiu`.

## Exemplos

**JavaScript (web):**

```js
const API = 'https://ubs-backend-90zn.onrender.com';

async function login(email, senha) {
  const r = await fetch(`${API}/auth/login`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ email, senha }),
  });
  if (!r.ok) throw new Error('E-mail ou senha inválidos');
  const { accessToken } = await r.json();
  localStorage.setItem('token', accessToken);
}

async function api(caminho, opcoes = {}) {
  const r = await fetch(`${API}${caminho}`, {
    ...opcoes,
    headers: {
      'Content-Type': 'application/json',
      Authorization: `Bearer ${localStorage.getItem('token')}`,
      ...(opcoes.headers ?? {}),
    },
  });
  if (r.status === 401) { /* token ausente ou expirado: voltar para o login */ }
  return r.json();
}

// const fila = await api('/fila?profissionalId=2');
```

**Kotlin (Android, OkHttp):**

```kotlin
val cliente = OkHttpClient()
val base = "https://ubs-backend-90zn.onrender.com"

fun login(cpfOuEmail: String, senha: String): String? {
    val corpo = """{"login":"$cpfOuEmail","senha":"$senha"}"""
        .toRequestBody("application/json".toMediaType())
    val pedido = Request.Builder().url("$base/paciente/login").post(corpo).build()
    cliente.newCall(pedido).execute().use { resposta ->
        if (!resposta.isSuccessful) return null
        return JSONObject(resposta.body!!.string()).getString("accessToken")
    }
}

fun fila(token: String, profissionalId: Int): String {
    val pedido = Request.Builder()
        .url("$base/paciente/fila?profissionalId=$profissionalId")
        .header("Authorization", "Bearer $token")
        .build()
    cliente.newCall(pedido).execute().use { return it.body!!.string() }
}
```

O app precisa da permissão `INTERNET` no `AndroidManifest.xml`. Chame a API fora da thread principal (corrotina ou `Dispatchers.IO`).

## Contas de teste

Peça ao João a senha da funcionária de teste (`mariana.ferreira@example.com`) e do paciente de teste (CPF `111.456.789-22`).

## Fila: prioridade, chamar próximo, ausência e pausa (web do atendente)

Todas exigem `Authorization: Bearer <token do funcionário>`.

| Botão da tela | Rota | Corpo | O que muda |
|---|---|---|---|
| Chamar próximo | `POST /fila/proximo` | `{ "profissionalId": 1 }` | o próximo da fila fica **em chamada** (`chamadoEm` preenchido; `status` continua `AGUARDANDO`) |
| Chamar novamente | `PATCH /fila/:id/chamar-novamente` | — | `chamadoEm` volta para agora (reinicia o "Chamada há 00:42") |
| Iniciar atendimento | `PATCH /fila/:id/iniciar` | — | `status: "EM_ATENDIMENTO"` |
| Registrar ausência | `PATCH /fila/:id/ausencia` | — | `ausente: true` e `status: "CANCELADO"` (sai da fila) |
| Finalizar atendimento | `PATCH /fila/:id/status` | `{ "status": "FINALIZADO" }` | sai da fila como atendido |
| Pausar fila | `PATCH /fila/profissionais/:id/pausar` | — | profissional com `filaPausada: true` |
| Retomar fila | `PATCH /fila/profissionais/:id/retomar` | — | profissional com `filaPausada: false` |
| Alterar prioridade | `PATCH /fila/:id/prioridade` | `{ "prioridade": "NORMAL" \| "PREFERENCIAL" \| "URGENTE" }` | atendimento atualizado |

Como montar a tela:
- **Em chamada** = item de `GET /fila?profissionalId=1` com `status: "AGUARDANDO"` e `chamadoEm` preenchido. O contador "Chamada há 00:42" é `agora - chamadoEm`.
- **Aguardando** = itens com `chamadoEm: null`. Contagem "4 aguardando · 1 em chamada" é feita pelo front.
- **Consultório** vem de `profissional.consultorio` (em `GET /fila/profissionais` e em cada item da fila).
- **Pausada?** vem de `filaPausada` em `GET /fila/profissionais`.
- **Tag de prioridade** (Normal, Preferencial) vem de `prioridade`. Para "Idoso 60+", calcule a idade a partir de `paciente.dataNascimento`.
- A fila (`GET /fila`) e a do app (`GET /paciente/fila`) são ordenadas assim: quem foi chamado ou está em atendimento primeiro, depois URGENTE, PREFERENCIAL e NORMAL; em empate, hora de chegada.
- Erros: `409 "A fila está pausada"` ao chamar o próximo; `404 "Não há pacientes aguardando"`; `400` ao iniciar sem ter chamado, chamar novamente sem estar em chamada, ou alterar prioridade/registrar ausência de quem não está na fila.

## Cadastro de consulta (tela Consultas da web)

Campos do formulário e de onde vêm:

| Campo | Origem |
|---|---|
| Tipo de consulta (especialidade) | agrupar `cargo` de `GET /fila/profissionais` |
| Médico | `GET /fila/profissionais`, filtrando pelo `cargo` escolhido |
| Data | escolhida no calendário (`AAAA-MM-DD`) |
| Horário | `GET /consultas/horarios?profissionalId=2&data=2026-11-20` → `{ "horarios": ["08:00", "08:30", ...] }` (só os livres) |
| Prioridade | `NORMAL`, `PREFERENCIAL` ou `URGENTE` |

Salvar: `POST /consultas`
```json
{ "pacienteId": 1, "profissionalId": 2, "data": "2026-11-20", "horario": "08:30", "prioridade": "NORMAL" }
```
- `data` e `horario` são opcionais, mas vão juntos. Sem eles, a consulta entra na fila agora.
- `prioridade` é opcional (padrão `NORMAL`).
- Erros: `400` (prioridade, data ou horário inválidos), `404` (paciente ou profissional), `409 "Horário indisponível para este profissional"`.
- Consultas marcadas para dias futuros só aparecem na fila (`GET /fila`) no próprio dia. Em `GET /consultas?data=AAAA-MM-DD` aparecem na data marcada.

## Cadastro do paciente pelo app

`POST /paciente/cadastro` é **pública** (sem token). O paciente se cadastra e já recebe o token, então o app não precisa chamar o login depois.

```json
{
  "nome": "Ana Lima",
  "cpf": "123.456.789-09",
  "senha": "segredo1",
  "email": "ana@email.com",
  "telefone": "(88) 99999-0000",
  "dataNascimento": "1990-02-10",
  "endereco": "Rua A, 10, Centro, Quixadá",
  "cartaoSus": "700000000000001",
  "cep": "63900-000"
}
```

- Obrigatórios: `nome`, `cpf` (11 dígitos, com ou sem pontuação) e `senha` (mínimo 6 caracteres).
- Opcionais: `email`, `telefone`, `dataNascimento` (AAAA-MM-DD, não pode ser futura), `endereco`, `cartaoSus` (15 dígitos) e `cep` (8 dígitos). Pontuação em `cartaoSus` e `cep` é aceita e removida.
- Resposta `201`: `{ accessToken, paciente: { id, nome, cpf (mascarado), dataNascimento, email, telefone, endereco } }`.
- Erros: `400` com a mensagem do campo inválido; `409` quando CPF, e-mail ou Cartão SUS já estão cadastrados.
- O CEP pode ser consultado no ViaCEP pelo próprio app para preencher o `endereco`.
- A web do atendente continua cadastrando por `POST /pacientes`, que também aceita `cartaoSus` e `cep`.

## Estimativa de espera

- **App:** `GET /paciente/estimativa?profissionalId=2` (token de paciente; o parâmetro é opcional) devolve `{ profissional, minhaPosicao, aFrente, estimativaMinutos }`. Se o paciente não está na fila, os três últimos campos vêm `null`.
- **Web:** cada item de `GET /fila` traz `estimativaMinutos`.
- Cálculo: pessoas à frente x tempo médio do profissional (15 minutos por padrão).
- Ajustar o tempo médio: `PATCH /fila/profissionais/{id}/tempo-medio` `{ "minutos": 20 }` (inteiro de 1 a 240).

## Notificações push (FCM)

- O app registra o token do aparelho: `PATCH /paciente/fcm-token` `{ "token": "..." }` (token de paciente).
- Quando o atendente usa **Chamar próximo** ou **Chamar novamente**, o back envia a notificação "Sua vez chegou" com o consultório. A mensagem chega com `data: { "tipo": "CHAMADA" }`.
- Sem credencial do Firebase no servidor, nada é enviado e a fila funciona normalmente.
- Configuração no servidor (Render): variável `FIREBASE_SERVICE_ACCOUNT` com o JSON da conta de serviço (puro ou em base64) e o pacote `firebase-admin` instalado.

## Busca sem acento

`GET /pacientes?busca=jose` encontra "José"; a busca também aceita CPF (com ou sem pontuação) e Cartão SUS. O mesmo vale para `busca` em `GET /fila`.
