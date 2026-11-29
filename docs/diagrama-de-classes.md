# 🧩 Diagrama de Classes

[⬅ Voltar ao README Principal](../README.md)

---

## 📌 Sumário
- [1. Representação do Diagrama de Classes](#1-representação-do-diagrama-de-classes)
- [2. Especificação em Mermaid](#2-especificação-em-mermaid)
- [3. Descrição das Classes e Métodos](#3-descrição-das-classes-e-métodos)
- [4. Relacionamentos entre as Classes](#4-relacionamentos-entre-as-classes)
- [5. Dinâmica do Domínio no Atendimento](#5-dinâmica-do-domínio-no-atendimento)

---

## 1. Representação do Diagrama de Classes

O diagrama de classes modela a estrutura de entidades, persistência e as operações centrais do domínio de controle de prioridades, filas de atendimento, consultórios e solicitações de saída da UBS:

<p align="center">
  <img src="diagramas/diagramas-vezcerta/00-diagrama-de-classes.png" width="85%" alt="Diagrama de Classes Saude Digital" />
</p>

---

## 2. Especificação em Mermaid

```mermaid
classDiagram
    class Usuario {
        <<abstract>>
        -int id
        -string nome
        -string login
        -string senhaHash
        -string perfil
        +autenticar() boolean
        +encerrarSessao() void
    }

    class Paciente {
        -string cns
        -string cpf
        -string telefone
        -date dataNascimento
        -string endereco
    }

    class Atendente {
        -string cargo
    }

    class Profissional {
        -int id
        -string nome
        -string especialidade
    }

    class Atendimento {
        -int id
        -datetime dataHoraChegada
        -string status
        -string prioridade
        -string motivoPrioridade
        -string senha
        +criarAtendimento() void
        +atualizarStatus() void
        +alterarPrioridade() void
        +consultarPosicao() int
        +solicitarSaida() SolicitacaoSaida
    }

    class FilaAtendimento {
        -int id
        -string nome
        +adicionarAtendimento() void
        +removerAtendimento() void
        +atualizarOrdem() void
        +consultarFila() List~Atendimento~
        +chamarProximo() Atendimento
        +registrarAusencia() void
    }

    class Consultorio {
        -int id
        -string nome
        -int tempoMedioAtendimento
        -string status
        +pausar() void
        +retomar() void
    }

    class SolicitacaoSaida {
        -int id
        -datetime dataHora
        -string status
        -string motivoRecusa
        +aceitar() void
        +recusar() void
    }

    class Notificacao {
        -int id
        -string tipo
        -string mensagem
        -datetime dataHora
    }

    Usuario <|-- Paciente
    Usuario <|-- Atendente
    Paciente "1" --> "0..*" Atendimento : possui
    Atendente "1" --> "0..*" SolicitacaoSaida : analisa
    Atendimento "1" --> "0..*" SolicitacaoSaida : gera
    Atendimento "1" --> "0..*" Notificacao : dispara
    FilaAtendimento "1" o-- "0..*" Atendimento : organiza
    Consultorio "1" --> "1" FilaAtendimento : tem
    Profissional "0..*" --> "1" Consultorio : atendem
```

---

## 3. Descrição das Classes e Métodos

### 3.1 `Usuario`
Classe abstrata que representa os usuários com acesso autenticado ao sistema. Serve de base para `Paciente` e `Atendente`.
- **Atributos**:
  - `id`: identificador numérico único.
  - `nome`: nome completo do usuário.
  - `login`: identificação para autenticação (e-mail institucional).
  - `senhaHash`: credencial criptografada.
  - `perfil`: nível de acesso no sistema.
- **Métodos**:
  - `autenticar()`: valida as credenciais, emite o token JWT de sessão e retorna se a autenticação foi bem-sucedida.
  - `encerrarSessao()`: invalida a sessão ativa.

### 3.2 `Paciente`
Especialização da classe `Usuario`. Representa os cidadãos atendidos pela unidade de saúde, que também acessam o aplicativo mobile.
- **Herança**: estende `Usuario` (reaproveitando autenticação e perfil).
- **Atributos Adicionais**:
  - `cns`: número do Cartão Nacional de Saúde.
  - `cpf`: CPF do paciente.
  - `telefone`: contato telefônico para envio futuro de SMS/WhatsApp.
  - `dataNascimento`: data de nascimento.
  - `endereco`: endereço residencial.

### 3.3 `Atendente`
Especialização da classe `Usuario`. Representa os operadores da recepção que gerenciam as filas e analisam as solicitações de saída.
- **Herança**: estende `Usuario` (reaproveitando autenticação e perfil).
- **Atributos Adicionais**:
  - `cargo`: função exercida na UBS.

### 3.4 `Profissional`
Representa os profissionais de saúde que atuam nos consultórios da UBS. Não herda de `Usuario`.
- **Atributos**:
  - `id`: identificador único do profissional.
  - `nome`: nome completo.
  - `especialidade`: área de atuação (ex.: Clínico Geral).

### 3.5 `Atendimento`
Registra a jornada do paciente durante uma visita específica à UBS.
- **Atributos**:
  - `id`: identificador único do ciclo de atendimento.
  - `dataHoraChegada`: carimbo de data e hora do registro de entrada.
  - `status`: situação atual (`Aguardando` → `Em Atendimento` → `Finalizado`, `Cancelado` ou `Ausente`).
  - `prioridade`: classificação do atendimento na fila (convencional ou prioritário).
  - `motivoPrioridade`: justificativa registrada para a prioridade, utilizada em auditoria.
  - `senha`: código alfanumérico visível da chamada.
- **Métodos**:
  - `criarAtendimento()`: instancia uma nova entrada de atendimento.
  - `atualizarStatus()`: altera a etapa do paciente no fluxo.
  - `alterarPrioridade()`: altera a prioridade do atendimento mediante motivo informado.
  - `consultarPosicao()`: calcula e devolve a colocação atual do atendimento na fila.
  - `solicitarSaida()`: gera uma `SolicitacaoSaida` a partir do pedido de cancelamento do paciente.

### 3.6 `FilaAtendimento`
Controla a organização dinâmica da sequência de pacientes de cada consultório.
- **Atributos**:
  - `id`: identificador único da fila.
  - `nome`: identificação do consultório ou profissional (ex.: *Dr. Ricardo Mendes - Clínico Geral*).
- **Métodos**:
  - `adicionarAtendimento()`: insere um novo atendimento na fila conforme a prioridade.
  - `removerAtendimento()`: desassocia um atendimento por desistência ou finalização.
  - `atualizarOrdem()`: recalcula dinamicamente a ordenação considerando intercalação de prioridades.
  - `consultarFila()`: retorna a lista de atendimentos em espera.
  - `chamarProximo()`: seleciona e retorna o próximo atendimento a ser chamado.
  - `registrarAusencia()`: marca o paciente chamado como ausente e o retira da contagem ativa.

### 3.7 `Consultorio`
Representa o consultório da UBS e controla o andamento da sua fila.
- **Atributos**:
  - `id`: identificador único do consultório.
  - `nome`: identificação do consultório.
  - `tempoMedioAtendimento`: tempo médio de atendimento, usado como referência nas estimativas de espera.
  - `status`: situação do consultório (`Ativo` ou `Em Pausa`).
- **Métodos**:
  - `pausar()`: altera o status para `Em Pausa`, interrompendo as chamadas.
  - `retomar()`: altera o status para `Ativo`, liberando novamente as chamadas.

### 3.8 `SolicitacaoSaida`
Registra o pedido de cancelamento feito pelo paciente e a decisão do atendente.
- **Atributos**:
  - `id`: identificador único da solicitação.
  - `dataHora`: momento em que a solicitação foi registrada.
  - `status`: situação da solicitação (pendente, aprovada ou negada).
  - `motivoRecusa`: justificativa informada pelo atendente quando a solicitação é recusada.
- **Métodos**:
  - `aceitar()`: aprova a solicitação, resultando na remoção do paciente da fila.
  - `recusar()`: nega a solicitação e registra o motivo.

### 3.9 `Notificacao`
Representa os avisos enviados ao paciente sobre o andamento do seu atendimento.
- **Atributos**:
  - `id`: identificador único da notificação.
  - `tipo`: categoria do aviso (ex.: chamada, mudança de posição, decisão de cancelamento).
  - `mensagem`: texto exibido ao paciente.
  - `dataHora`: momento do envio.

---

## 4. Relacionamentos entre as Classes

- **`Usuario <|-- Paciente` e `Usuario <|-- Atendente` (Herança)**: pacientes e atendentes são usuários com credenciais e perfil de acesso.
- **`Paciente 1 ──> 0..* Atendimento` (Associação — possui)**: um paciente pode possuir múltiplos atendimentos ao longo do tempo, mantendo histórico de visitas.
- **`FilaAtendimento 1 ──◇ 0..* Atendimento` (Agregação — organiza)**: a fila agrupa dinamicamente múltiplos atendimentos ativos; o atendimento existe independente da fila.
- **`Atendimento 1 ──> 0..* SolicitacaoSaida` (Associação — gera)**: um atendimento pode gerar solicitações de saída.
- **`Atendente 1 ──> 0..* SolicitacaoSaida` (Associação — analisa)**: um atendente analisa múltiplas solicitações, aceitando ou recusando cada uma.
- **`Atendimento 1 ──> 0..* Notificacao` (Associação — dispara)**: um atendimento dispara notificações ao longo do seu ciclo (chamada, mudança de posição, decisão de cancelamento).
- **`Consultorio 1 ── 1 FilaAtendimento` (Associação — tem)**: cada consultório possui uma fila de atendimento.
- **`Profissional 0..* ──> 1 Consultorio` (Associação — atendem)**: vários profissionais atendem em um mesmo consultório.

---

## 5. Dinâmica do Domínio no Atendimento

A interação entre as classes reflete a jornada real na UBS:

$$\text{Paciente} \longrightarrow \text{Atendimento} \longrightarrow \text{FilaAtendimento} \longrightarrow \text{Notificação ao Celular}$$

1. O paciente chega à UBS e seu **Atendimento** é registrado, com a prioridade e o motivo, quando houver.
2. O atendimento é integrado à **FilaAtendimento** do **Consultório**, que o organiza conforme a prioridade.
3. O atendente chama o próximo da fila e o sistema dispara uma **Notificação** ao paciente, que acompanha o avanço pelo seu smartphone.
4. Se o paciente desistir, o atendimento gera uma **SolicitacaoSaida**, que é analisada por um **Atendente** e, se aprovada, remove o paciente da fila.
5. O consultório pode pausar e retomar a sua fila a qualquer momento, o que atualiza as estimativas de espera.

---

[⬅ Voltar ao README Principal](../README.md)
