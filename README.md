# 🏥 Saude Digital — Sistema de Gestão e Acompanhamento de Filas (UBS)

> **Solução Web e Mobile para gerenciamento, organização e acompanhamento em tempo real das filas de atendimento da UBS Rosália Mota Almeida — Quixeramobim.**

[![GitHub Repo](https://img.shields.io/badge/GitHub-VezCerta%2Fsaude__digital-181717?style=flat&logo=github)](https://github.com/VezCerta/saude_digital)
[![Figma](https://img.shields.io/badge/Figma-Protótipo_Alta_Fidelidade-F24E1E?style=flat&logo=figma)](https://www.figma.com/proto/rKSutBgNt2mCGvUYm8cOHF/Prot%C3%B3tipo-de-Alta-Fidelidade---UBS)
[![Documento v1.1](https://img.shields.io/badge/Doc-Especificação_de_Requisitos_v1.1-blue?style=flat&logo=adobeacrobatreader)](./Documento%20de%20Especificac%CC%A7a%CC%83o%20de%20Requisitos%20v1.1.pdf)

---

## 👥 Equipe do Projeto

- **Maria Eduarda Spinosa Braga Leandro**
- **Rian Cristhian Brito da Silva**
- **Talles André Lopes Lima**
- **Francisca Issllany de Sousa Braga**
- **João Luiz Bezerra das Chagas**

---

## 💡 Sobre o Projeto

O **Saude Digital** é um sistema projetado para sanar os principais gargalos enfrentados nas salas de espera da atenção básica do SUS, tendo como unidade de validação e implantação a **UBS Rosália Mota Almeida em Quixeramobim**.

### ⚠️ O Problema
- Aglomeração constante e desconforto nas salas de espera da unidade básica.
- Ansiedade dos pacientes pela falta de visibilidade da sua colocação e da previsão de chamada.
- Sobrecarga contínua na equipe de recepção e triagem com interrupções frequentes para responder sobre o andamento das filas.

### ✨ A Solução Proposta
Uma plataforma unificada em **monorepo** composta por três frentes integradas:
1. **Backend API (`backend/`)**: API REST em NestJS com persistência no PostgreSQL via TypeORM e autenticação JWT para clientes Web e Mobile.
2. **Painel Web Desktop para Atendentes (`web/`)**: interface em React + React Router para gestão da fila por profissional, cadastro de pacientes e consultas, registro de chamadas/ausências e gerenciamento de solicitações de saída.
3. **Aplicativo Nativo Android para Pacientes (`mobile/`)**: aplicativo em Kotlin e Jetpack Compose seguindo o padrão arquitetural **MVVM**, com login, acompanhamento de posição na fila, histórico/unidades e solicitação de cancelamento.

---

## 🏗️ Arquitetura do Sistema

O projeto adota uma arquitetura **Cliente-Servidor em 3 Camadas** organizada em um único repositório (`VezCerta/saude_digital`):

### 1. Backend — Monólito Modular (`backend/`)
- **Stack**: NestJS, TypeScript, TypeORM, PostgreSQL, JWT.
- **Organização por módulos de domínio** (`backend/src/`):
  - `auth/` — autenticação e emissão/validação de tokens JWT.
  - `pacientes/` — cadastro e consulta de pacientes.
  - `consultas/` — registro e gestão de atendimentos/consultas.
  - `fila/` — ordenação, prioridades, chamada de próximo, pausa e retomada.
  - `paciente-app/` — endpoints dedicados ao aplicativo do paciente.
  - `solicitacoes-saida/` — fluxo de solicitação e aprovação/recusa de cancelamento.
  - `entities/` — entidades persistidas via TypeORM.

### 2. Frontend Web (`web/`)
- **Stack**: React, React Router (SSR), TypeScript, Vite, Tailwind CSS.
- **Organização** (`web/app/`):
  - `pages/` — páginas de autenticação (`auth/login.tsx`), fila (`fila.tsx`), consultas (`consultas/`), saídas (`saidas.tsx`) e perfil (`perfil.tsx`).
  - `layouts/` — `AuthLayout.tsx` e `MainLayout.tsx` (incluindo verificação de sessão autenticada e redirecionamento para login).
  - `components/` — componentes reutilizáveis de UI e domínio (`fila/`, `perfil/`, `saidas/`, `ui/`).
  - `services/` e `types/` — comunicação HTTP com a API e tipagens compartilhadas.

### 3. Aplicativo Mobile — Padrão MVVM (`mobile/`)
- **Stack**: Kotlin, Jetpack Compose, Android Lifecycle (`ViewModel`).
- **Camadas MVVM** (`mobile/app/src/main/java/com/vezcerta/saudedigital/`):
  - **View (`screens/`, `components/`)**: telas e componentes declarativos em Jetpack Compose (`LoginScreen`, `FilaScreen`, `CadastroScreen`, `ChangePositionScreen`, `Perfil`, `Unidades`) que observam o estado exposto pela ViewModel.
  - **ViewModel (`LoginViewModel`, `FilaViewModel`)**: gerencia os estados reativos da interface, coordena ações do usuário e isola a lógica de apresentação do ciclo de vida das telas.
  - **Model / Data (`*Repository`, `*UiState`, `network/`)**: modelos de estado (`LoginUiState`, `HomeUiState`, `PerfilUiState`), repositórios (`LoginRepository`, `FilaRepository`) e camada de rede/sessão (`ApiClient`, `SessionManager`).

---

## 📚 Documentação e Diagramas do Projeto

| Documento | Descrição | Principais Tópicos |
| :--- | :--- | :--- |
| 📄 **[Requisitos v1.1 (Atual)](./Documento%20de%20Especificac%CC%A7a%CC%83o%20de%20Requisitos%20v1.1.pdf)** | Especificação atualizada de requisitos | • Requisitos funcionais e não funcionais<br>• Regras de negócio atualizadas<br>• Histórico: [Versão v1.0](./Documento%20de%20Especifica%C3%A7%C3%A3o%20de%20Requisitos%20v1.0.pdf) |
| 🎨 **[Protótipo, Telas e Validação](docs/prototipo-e-interfaces.md)** | Especificação visual e evidências com o cliente | • Links interativos no Figma<br>• Paleta de cores e identidade visual<br>• Telas Mobile e Web<br>• Validação com técnica de enfermagem |
| 🧩 **[Diagrama de Classes](docs/diagrama-de-classes.md)** | Modelagem estrutural orientada a objetos | • Diagrama atualizado (`00-diagrama-de-classes.png`) e Mermaid<br>• Entidades, atributos, operações e relacionamentos |
| 🔄 **[Diagramas de Atividades](docs/diagramas-de-atividades.md)** | Modelagem dinâmica dos fluxos em raias (UML) | • 8 fluxos atualizados em `docs/diagramas/diagramas-vezcerta/` (`01` a `08`)<br>• Cadastro, visualização, cancelamento, chamada, pausa e prioridade |
| 🏗️ **[Arquitetura e Tecnologias](docs/arquitetura.md)** | Decisões arquiteturais e stack técnica | • Modelo Cliente-Servidor em 3 Camadas<br>• Módulos da API REST em NestJS + TypeORM |

---

## 📦 Como Clonar e Executar

O código-fonte e a documentação estão centralizados neste **monorepo** (sem necessidade de submódulos Git):

```bash
git clone https://github.com/VezCerta/saude_digital.git
cd saude_digital
```

---

## 📂 Estrutura de Diretórios do Repositório

```text
saude_digital/
├── Documento de Especificação de Requisitos v1.1.pdf # Especificação de requisitos atual (v1.1)
├── Documento de Especificação de Requisitos v1.0.pdf # Especificação de requisitos anterior (v1.0)
├── Protótipo de Alta Fidelidade - UBS/               # Exportações das telas do Figma (mobile/ e web/)
├── registro de entrevista.jpeg                       # Evidência da validação com a cliente
├── docs/                                             # Documentação modularizada
│   ├── arquitetura.md                                # Arquitetura, módulos e stack técnica
│   ├── diagrama-de-classes.md                        # Diagrama de Classes UML e Mermaid
│   ├── diagramas-de-atividades.md                    # Diagramas de atividades UML por fluxo
│   ├── prototipo-e-interfaces.md                     # Telas, cores e validação com o cliente
│   ├── cores/                                        # Amostras das cores da paleta
│   └── diagramas/
│       └── diagramas-vezcerta/                       # Diagramas UML atualizados (.png e .asta)
│           ├── 00-diagrama-de-classes.png
│           ├── 01-cadastro-e-adicao-a-fila.png
│           ├── 02-visualizacao-da-fila.png
│           ├── 03-solicitar-cancelamento.png
│           ├── 04-gerenciar-solicitacoes-de-cancelamento.png
│           ├── 05-gerenciamento-de-fila-e-baixa.png
│           ├── 06-chamar-proximo-e-registrar-ausencia.png
│           ├── 07-pausar-e-retomar-a-fila.png
│           ├── 08-alterar-prioridade.png
│           └── diagramas-vezcerta.asta
├── backend/                                          # API REST (NestJS + TypeORM + PostgreSQL)
├── web/                                              # Painel Web Desktop (React + React Router + Tailwind)
├── mobile/                                           # App Android Nativo (Kotlin + Jetpack Compose + MVVM)
└── README.md                                         # Ponto de entrada do repositório
```
