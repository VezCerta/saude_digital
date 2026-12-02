# 🏗️ Arquitetura do Sistema e Stack Tecnológica

[⬅ Voltar ao README Principal](../README.md)

---


**Estilo:** cliente-servidor sobre uma API REST sem estado (stateless). Dois clientes (web e Android) consomem o mesmo **monólito modular** em NestJS, que persiste em um PostgreSQL. Um único deploy de backend, sem microsserviços: para o tamanho da equipe e do domínio, isso mantém a operação simples e ainda separa as responsabilidades por módulo.

```mermaid
flowchart LR
    subgraph Clientes
        Web["Web<br/>React Router (SSR)<br/>atendente"]
        App["App Android<br/>Compose + MVVM<br/>paciente"]
    end
    subgraph Servidor["Backend (NestJS)"]
        Guards["Guards JWT<br/>funcionário | paciente"]
        Mod["Módulos: auth, pacientes, consultas,<br/>fila, solicitações de saída, paciente-app"]
        Guards --> Mod
    end
    Web -->|"REST/JSON + Bearer"| Guards
    App -->|"REST/JSON + Bearer<br/>polling a cada 15 s"| Guards
    Mod -->|"TypeORM"| DB[("PostgreSQL")]
    Mod -.->|"firebase-admin (opcional)"| FCM["Firebase<br/>Cloud Messaging"]
    FCM -.->|push| App
```

### Backend: monólito modular em camadas

Cada módulo segue **Controller → Service → Repository (TypeORM) → Entity**: o controller cuida de HTTP e Swagger, o service concentra a regra de negócio e o acesso a dados passa por `Repository<T>` injetado. Os módulos são `auth`, `pacientes`, `consultas`, `fila`, `solicitacoes-saida`, `paciente-app` (rotas do app) e `notificacoes`.

- **Regra de negócio isolada em funções puras** (`fila/ordenacao.ts`): a fila é ordenada por prioridade (urgente, preferencial, normal), com desempate por hora de chegada; quem já foi chamado ou está em atendimento fica no topo e não é ultrapassado. A estimativa de espera é `(posição − 1) × tempo médio do profissional` (padrão de 15 min, RF004). Por serem puras, são testáveis sem banco.
- **Segurança com "negar por padrão"**: o `AutenticacaoGuard` é global (`APP_GUARD`) e exige token de funcionário em toda rota, exceto uma lista explícita de rotas públicas e as que declaram o próprio guard. O `PacienteAuthGuard` só aceita tokens com `tipo: 'paciente'`. Assim, um token de paciente nunca abre rota de atendente e vice-versa. Senhas com bcrypt; JWT com validade de 8 h.
- **Privacidade por contrato**: a fila exposta ao paciente devolve só posição, nome e o destaque `voce`; dados pessoais de outros pacientes não saem do servidor.
- **Notificação é opcional**: o `NotificacaoService` entra no `FilaService` como dependência `@Optional()`. Sem credencial do Firebase, a fila funciona igual, só não há push.
- **Esquema do banco é explícito**: `synchronize: false` e DDL versionado à mão em `backend/sql/`. Há controle total do esquema, ao custo de não ter migrations automáticas.

Modelo de domínio (`Paciente`, `Profissional`, `Atendimento`, `Triagem`, `SolicitacaoSaida`, `Usuario`): [docs/diagrama-de-classes.md](docs/diagrama-de-classes.md).

### Web: páginas, componentes e serviços

```text
pages/      uma por rota (routes.ts); guardam o estado da tela (useState/useEffect)
layouts/    AuthLayout e MainLayout (moldura + guarda de sessão)
components/ ui/ (genéricos) e fila/, perfil/, saidas/ (de domínio)
services/   acesso HTTP à API; types/ e utils/ de apoio
```

- A renderização no servidor está ligada (`ssr: true`), por isso qualquer acesso a `window`/`localStorage` é protegido (`typeof window === "undefined"`). O token fica em `localStorage`/`sessionStorage`.
- Não há store global nem `loader`s: cada página busca seus dados no cliente. É simples e suficiente para o tamanho atual.
- O `MainLayout` redireciona para o login quando não há token. Isso é só **experiência de uso**; a autorização de verdade é a do backend.
- **Dívida conhecida:** existem dois estilos de acesso HTTP. `auth` e `perfil` usam `apiClient` (`services/api.ts`); `fila`, `consultas` e `solicitacoes` chamam `fetch` direto com `API_URL`. `fila.ts` e `consultas.ts` ainda carregam dados de exemplo (mock) de antes da integração.

### Mobile: MVVM com fluxo unidirecional

```text
Screen (Composable) ──ação──▶ ViewModel ──▶ Repository ──▶ ApiClient (Ktor) ──▶ API
        ▲                        │
        └───── StateFlow<UiState> + Channel<Event> (eventos únicos)
```

- **View**: `*Screen.kt` só desenha o `UiState` e dispara ações; não tem regra nem acesso a rede.
- **ViewModel**: dono do estado (`MutableStateFlow<UiState>`), cancela jobs ao recarregar e usa `Channel` para eventos que acontecem uma única vez (como `LoginRealizado` e `PosicaoAlterada`); o que precisa sobreviver a uma recomposição, como o diálogo de cancelamento, fica no `UiState`.
- **Repository**: interface + implementação, injetada por construtor com valor padrão, o que permite testar a ViewModel com um repositório falso. Falhas de rede/HTTP são convertidas em `ApiResult.Erro` pelo `ApiInterceptor`, então **a camada de dados não lança exceção**.
- **Rede e sessão**: `ApiClient` (singleton Ktor com Jackson, timeouts e `Authorization` automático) e `SessionManager` (token e dados do paciente em `SharedPreferences`, expostos como `StateFlow`).
- **Injeção de dependência manual** via `ViewModelProvider.Factory` (`companion object factory`), sem Hilt/Koin: menos peso para um app com poucas telas.
- **Navegação** por máquina de estados simples (`enum Tela` e `NavigationTab` na `MainActivity`), sem Navigation Compose.
- **Tempo quase real**: sem WebSocket. A tela da fila atualiza a cada 15 s (polling) e o servidor complementa com push quando configurado.
- **Mapa offline**: MapLibre com `cidade.mbtiles` embutido no APK, então a tela de unidades não depende de rede nem de chave de API.

### Decisões e limitações

| Decisão | Por quê | Custo |
| --- | --- | --- |
| Monólito modular | Equipe pequena, um deploy, módulos já separados | Escala como uma peça só |
| Polling (15 s) + push, sem WebSocket | Implementação simples e robusta no plano gratuito | Atraso de até 15 s e tráfego extra |
| JWT sem estado, 8 h, sem refresh | Sem sessão no servidor | Não há logout nem revogação no servidor |
| Dois tokens e dois guards (funcionário/paciente) | Isolamento claro entre perfis | Sem papéis granulares dentro do atendimento |
| SQL versionado à mão | Esquema sob controle explícito | Sem migrations automáticas |
| Token do app em `SharedPreferences` | Simples | Sem criptografia em repouso; candidato a `EncryptedSharedPreferences` |
| Backend no plano gratuito do Render | Custo zero | Primeira chamada após ociosidade leva ~50 s |

Detalhes complementares em [docs/arquitetura.md](docs/arquitetura.md).

---

[⬅ Voltar ao README Principal](../README.md)
