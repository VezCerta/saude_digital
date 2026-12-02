# Saúde Digital

Sistema de filas para a **UBS Rosália Mota Almeida (Quixeramobim-CE)**. A recepção gerencia a fila de cada profissional em um painel web; o paciente acompanha a própria posição e pede cancelamento pelo celular, sem precisar ficar perguntando no balcão.

[![Requisitos v1.1](https://img.shields.io/badge/Requisitos-v1.1-blue?logo=adobeacrobatreader)](./Documento%20de%20Especificac%CC%A7a%CC%83o%20de%20Requisitos%20v1.1.pdf)
[![Figma](https://img.shields.io/badge/Figma-protótipo-F24E1E?logo=figma&logoColor=white)](https://www.figma.com/proto/rKSutBgNt2mCGvUYm8cOHF/Prot%C3%B3tipo-de-Alta-Fidelidade---UBS)
[![API](https://img.shields.io/badge/API-Swagger-85EA2D?logo=swagger&logoColor=black)](https://ubs-backend-90zn.onrender.com/docs)
[![APK](https://img.shields.io/badge/APK-última%20build-3DDC84?logo=android&logoColor=white)](https://github.com/VezCerta/saude_digital/releases/tag/mobile-latest)

## O problema

Sala de espera cheia, paciente sem saber quanto falta e recepção interrompida o tempo todo para responder "já é a minha vez?". O sistema tira essa pergunta do balcão: a posição na fila e a estimativa de espera ficam no app.

## Como funciona

Dois perfis de usuário, uma única API:

| Perfil | Cliente | O que faz |
| --- | --- | --- |
| Atendente / triagem | Web (desktop) | Vê a fila por profissional, cadastra pacientes e consultas, remove paciente da fila, aceita solicitações de saída, edita o próprio perfil |
| Paciente | App Android | Login por CPF ou e-mail, vê sua posição e quem está à frente (só nomes, sem dados pessoais dos outros), histórico de consultas, solicita cancelamento, cadastro pelo próprio app |

A API também guarda o token FCM do aparelho (`PATCH /paciente/fcm-token`) e envia notificação push via Firebase quando `FIREBASE_SERVICE_ACCOUNT` está configurada.

## Rodando localmente

Requisitos: Node 24, PostgreSQL com permissão para `CREATE EXTENSION pgcrypto`, e para o app, Android Studio com JDK 17+ e um dispositivo ou emulador com Android 11 (API 30) ou superior.

### 1. Backend

```bash
cd backend
npm ci
cp .env.example .env        # preencha DB_PASSWORD e adicione JWT_SECRET
```

O projeto usa `synchronize: false`, então o banco é montado pelos scripts de `backend/sql/`, **nesta ordem**:

```bash
psql -d ubs -f sql/01-estrutura.sql
psql -d ubs -f sql/02-dados-teste.sql   # troque SENHA_DE_TESTE no arquivo antes de rodar
psql -d ubs -f sql/03-prioridade-ausencia-pausa.sql
psql -d ubs -f sql/04-cadastro-estimativa-notificacao.sql
```

```bash
npm run start:dev           # http://localhost:3000, Swagger em /docs
```

| Variável | Obrigatória | Descrição |
| --- | --- | --- |
| `DB_HOST`, `DB_PORT`, `DB_USERNAME`, `DB_PASSWORD`, `DB_DATABASE` | sim | Conexão com o PostgreSQL (padrão `localhost:5432`, usuário `postgres`, banco `ubs`) |
| `JWT_SECRET` | sim | Chave de assinatura dos tokens; a API não sobe sem ela |
| `DB_SSL` | não | `false` (padrão), `true` (verifica certificado) ou `no-verify` |
| `CORS_ORIGINS` | não | Origens extras, separadas por vírgula. `localhost` em qualquer porta já é aceito |
| `PORT` | não | Padrão `3000` |
| `FIREBASE_SERVICE_ACCOUNT` | não | Credencial do Firebase (JSON ou base64). Sem ela, o push fica desligado |

### 2. Web

```bash
cd web
npm ci
npm run dev
```

Por padrão chama `http://localhost:3000`. Para apontar para outra API, defina `VITE_API_URL` (por exemplo, a de produção).

### 3. Mobile

Abra `mobile/` no Android Studio, ou:

```bash
cd mobile
./gradlew assembleDebug
```

O Gradle precisa achar o SDK: defina `ANDROID_HOME` ou crie `mobile/local.properties` com `sdk.dir=...`.

A URL da API está fixa em `mobile/app/src/main/java/com/vezcerta/saudedigital/network/ApiClient.kt` (`BASE_URL`, hoje a instância do Render). Para testar contra o backend local, troque por `http://10.0.2.2:3000/`.

> A API de produção roda no plano gratuito do Render e "dorme": a primeira chamada depois de um tempo parada pode levar cerca de 50 segundos. Acorde com `GET /fila/profissionais` antes de uma demonstração.

## Testes e qualidade

| Módulo | Testes | Cobertura |
| --- | --- | --- |
| backend | `npm test` (unitários), `npm run test:e2e` | `npm run test:cov` |
| web | `npm test`, `npm run typecheck` | `npm run test:cov` |
| mobile | `./gradlew :app:testDebugUnitTest` | `./gradlew :app:createDebugUnitTestCoverageReport` (JaCoCo, XML em `app/build/reports/coverage/test/debug/report.xml`) |

No mobile, telas Compose, tema e `MainActivity` ficam fora da métrica de cobertura (`sonar.coverage.exclusions` em `mobile/sonar-project.properties`); a cobertura vale para ViewModels, repositórios, estados e a camada de rede.

## CI/CD

Cada módulo tem seu workflow em `.github/workflows/` (`backend.yml`, `web.yml`, `mobile.yml`), disparado por pull request para `main` quando há mudança no próprio diretório:

1. build e testes com cobertura;
2. análise no SonarQube Cloud, aguardando o Quality Gate (projetos `VezCerta_saude_digital_{backend,web,mobile}`);
3. revisão automática de código com Gemini no PR;
4. ao **mergear** na `main`: backend publica no **Render**, web na **Vercel** e mobile atualiza a release [`mobile-latest`](https://github.com/VezCerta/saude_digital/releases/tag/mobile-latest) com o APK de debug.

O `quality-gate.yml` bloqueia o merge se algum módulo alterado reprovar no Sonar. Os segredos (`SONAR_TOKEN`, hooks de deploy do Render e da Vercel) ficam nos secrets do repositório.

## API

Documentação interativa em `/docs` de qualquer instância. Para um guia por tela (rotas, corpos e respostas de web e app, com exemplos), veja [backend/INTEGRACAO.md](backend/INTEGRACAO.md). Resumo das regras:

- tudo é JSON; exceto os logins (`POST /auth/login`, `POST /paciente/login`) e o cadastro do paciente (`POST /paciente/cadastro`), toda rota exige `Authorization: Bearer <token>`;
- erro vem como `{ message, error, statusCode }`;
- o app Android não depende de CORS.

## Documentação

| Documento | Conteúdo |
| --- | --- |
| [Requisitos v1.1](./Documento%20de%20Especificac%CC%A7a%CC%83o%20de%20Requisitos%20v1.1.pdf) | Especificação vigente ([v1.0](./Documento%20de%20Especifica%C3%A7%C3%A3o%20de%20Requisitos%20v1.0.pdf) fica como histórico) |
| [docs/arquitetura.md](docs/arquitetura.md) | Camadas, módulos e stack |
| [docs/diagrama-de-classes.md](docs/diagrama-de-classes.md) | Modelo de domínio |
| [docs/diagramas-de-atividades.md](docs/diagramas-de-atividades.md) | Oito fluxos de atividade em raias (imagens em `docs/diagramas/diagramas-vezcerta/`) |
| [docs/prototipo-e-interfaces.md](docs/prototipo-e-interfaces.md) | Telas, paleta e validação com a cliente |
| [backend/INTEGRACAO.md](backend/INTEGRACAO.md) | Guia de integração da API |

## Equipe

Maria Eduarda Spinosa Braga Leandro · Rian Cristhian Brito da Silva · Talles André Lopes Lima · Francisca Issllany de Sousa Braga · João Luiz Bezerra das Chagas
