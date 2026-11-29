# 🔄 Diagramas de Atividades

[⬅ Voltar ao README Principal](../README.md)

---

## 📌 Sumário
- [1. Visão Geral e Estrutura em Raias](#1-visão-geral-e-estrutura-em-raias)
- [2. Fluxos Operacionais Específicos em UML](#2-fluxos-operacionais-específicos-em-uml)
  - [Fluxo 1: Cadastro e Adição à Fila](#21-fluxo-1--cadastro-e-adição-à-fila)
  - [Fluxo 2: Visualização da Fila pelo Paciente](#22-fluxo-2--visualização-da-fila-pelo-paciente)
  - [Fluxo 3: Solicitar Cancelamento de Consulta (Paciente)](#23-fluxo-3--solicitar-cancelamento-de-consulta-paciente)
  - [Fluxo 4: Gerenciamento de Solicitações de Cancelamento (Atendente)](#24-fluxo-4--gerenciamento-de-solicitações-de-cancelamento-atendente)
  - [Fluxo 5: Gerenciamento da Fila e Baixa (Atendente)](#25-fluxo-5--gerenciamento-da-fila-e-baixa-atendente)
  - [Fluxo 6: Chamar Próximo e Registrar Ausência (Atendente)](#26-fluxo-6--chamar-próximo-e-registrar-ausência-atendente)
  - [Fluxo 7: Pausar e Retomar a Fila (Atendente)](#27-fluxo-7--pausar-e-retomar-a-fila-atendente)
  - [Fluxo 8: Alterar Prioridade (Atendente)](#28-fluxo-8--alterar-prioridade-atendente)

---

## 1. Visão Geral e Estrutura em Raias

A modelagem de atividades do sistema **Saude Digital** utiliza o conceito formal de raias (*swimlanes*), delimitando claramente a responsabilidade de cada ator durante o ciclo de atendimento na UBS Rosália Mota Almeida:

| Raia / Ator | Plataforma | Responsabilidades Principais |
| :--- | :--- | :--- |
| **Atendente** | Painel Web Desktop | Cadastro de pacientes, registro de chegada, definição de prioridades, chamada do próximo e baixa de atendimentos. |
| **Sistema Saude Digital** | Backend & Engine WebSocket | Validações de negócio, cálculo de prioridades, controle do estado da fila, envio de alertas instantâneos e auditoria. |
| **Paciente** | App Nativo (Jetpack Compose) | Visualização remota da posição e tempo estimado, solicitação de desistência voluntária e comparecimento. |

---

## 2. Fluxos Operacionais Específicos em UML

### 2.1 Fluxo 1 — Cadastro e Adição à Fila
Mapeia a entrada do paciente no fluxo da UBS pela recepção, com checagem de cadastro prévio e classificação de prioridade:

- **Raias**: `Atendente` e `Sistema`
- **Sequência de Ações**:
  1. O **Atendente** acessa a tela de cadastro e insere as informações do paciente.
  2. O **Sistema** verifica se o cadastro já existe:
     - *Se não existir*: habilita o formulário de novo cadastro e o **Atendente** preenche os dados básicos do paciente.
     - *Se já existir*: carrega e exibe os dados cadastrais do paciente automaticamente.
  3. Os dois caminhos se unem e o **Atendente** preenche as informações da consulta, avaliando se o paciente é prioridade:
     - *Não prioritário*: mantido como atendimento convencional.
     - *Prioritário*: registrado como prioritário com justificativa do motivo (idade, gestação, etc.).
  4. O **Atendente** confirma *"Adicionar à fila"*, e o **Sistema** exibe o paciente na lista de espera.

<p align="center">
  <img src="diagramas/diagramas-vezcerta/01-cadastro-e-adicao-a-fila.png" width="75%" alt="Diagrama de Atividades - Cadastro e Adição à Fila" />
</p>

---

### 2.2 Fluxo 2 — Visualização da Fila pelo Paciente
Descreve o fluxo de consulta remota da posição e estimativa de espera via dispositivo móvel:

- **Raias**: `Paciente` e `Sistema`
- **Sequência de Ações**:
  1. O **Paciente** acessa o sistema mobile e insere suas credenciais.
  2. O **Sistema** verifica os dados do paciente e valida as credenciais:
     - *Se inválidas*: exibe o erro de credenciais e o **Paciente** volta a informar os dados.
     - *Se válidas*: retorna a posição na fila juntamente com as informações da consulta agendada.
  3. O **Paciente** visualiza a sua colocação e as informações da consulta.

<p align="center">
  <img src="diagramas/diagramas-vezcerta/02-visualizacao-da-fila.png" width="75%" alt="Diagrama de Atividades - Visualização da Fila" />
</p>

---

### 2.3 Fluxo 3 — Solicitar Cancelamento de Consulta (Paciente)
Permite ao paciente solicitar a liberação da sua vaga na fila caso não possa aguardar. O pedido não cancela a consulta de imediato: ele fica **pendente** até a análise do atendente (ver [Fluxo 4](#24-fluxo-4--gerenciamento-de-solicitações-de-cancelamento-atendente)):

- **Raias**: `Paciente` e `Sistema`
- **Sequência de Ações**:
  1. O **Paciente** acessa o aplicativo mobile, escolhe a consulta e clica em *"Solicitar cancelamento"*.
  2. O **Sistema** exibe o modal de confirmação.
  3. O **Paciente** confirma o cancelamento.
  4. O **Sistema** registra a solicitação como pendente.
  5. O **Sistema** exibe o aviso *"Solicitação enviada"* e o **Paciente** visualiza o retorno na tela.

<p align="center">
  <img src="diagramas/diagramas-vezcerta/03-solicitar-cancelamento.png" width="75%" alt="Diagrama de Atividades - Solicitar Cancelamento de Consulta" />
</p>

---

### 2.4 Fluxo 4 — Gerenciamento de Solicitações de Cancelamento (Atendente)
Trata a análise e homologação das saídas solicitadas pelos pacientes pela recepção:

- **Raias**: `Atendente` e `Sistema`
- **Sequência de Ações**:
  1. O **Atendente** acessa a tela de solicitações de cancelamento, visualiza as solicitações pendentes e checa a existência de pedidos:
     - *Sem solicitações*: o **Sistema** exibe o aviso *"Não há solicitações"* e o fluxo se encerra.
     - *Com solicitações*: o **Atendente** seleciona o pedido e decide aceitar ou recusar:
       - *Recusar*: informa o motivo e o **Sistema** registra a solicitação como negada.
       - *Aceitar*: confirma a solicitação, o **Sistema** registra a solicitação como aprovada, remove o paciente da fila, altera o status do atendimento para cancelado e atualiza a ordenação da fila.
  2. Nos dois casos, o **Sistema** notifica o paciente sobre a decisão.

<p align="center">
  <img src="diagramas/diagramas-vezcerta/04-gerenciar-solicitacoes-de-cancelamento.png" width="75%" alt="Diagrama de Atividades - Solicitações de Cancelamento" />
</p>

---

### 2.5 Fluxo 5 — Gerenciamento da Fila e Baixa (Atendente)
Controla o encerramento da participação do paciente na fila, seja pela baixa da consulta (paciente atendido) ou pela remoção direta no balcão:

- **Raias**: `Atendente` e `Sistema`
- **Sequência de Ações**:
  1. O **Atendente** acessa o sistema com o seu usuário e seleciona a tela das filas.
  2. Avalia: *Paciente foi atendido?*
     - *Sim*: o **Atendente** dá baixa na consulta.
     - *Não*: o **Atendente** clica em *"Remover paciente da fila"*, o **Sistema** exibe a confirmação de remoção, o **Atendente** confirma e o **Sistema** processa a remoção do paciente.
  3. Os dois caminhos se unem e o **Sistema** atualiza a ordem da fila.

<p align="center">
  <img src="diagramas/diagramas-vezcerta/05-gerenciamento-de-fila-e-baixa.png" width="75%" alt="Diagrama de Atividades - Gerenciamento de Fila" />
</p>

---

### 2.6 Fluxo 6 — Chamar Próximo e Registrar Ausência (Atendente)
Controla a chamada do próximo paciente do consultório e o tratamento do não comparecimento. Considera a fila pausada, a fila vazia e a notificação ao paciente:

- **Raias**: `Atendente` e `Sistema`
- **Sequência de Ações**:
  1. O **Atendente** acessa a tela de controle da fila do consultório.
  2. O **Sistema** verifica se a fila está ativa:
     - *Fila em pausa*: exibe o aviso *"Fila em pausa"* e o fluxo se encerra.
     - *Fila ativa*: o **Atendente** clica em *"Chamar Próximo"*.
  3. O **Sistema** verifica se há paciente aguardando:
     - *Fila vazia*: exibe o aviso *"Fila vazia"* e o fluxo se encerra.
     - *Há paciente aguardando*: seleciona o próximo paciente (regra de intercalação), altera o status para *"Em Atendimento"*, encerra a solicitação de cancelamento pendente (se houver), envia a notificação de chamada (alerta e número do consultório) e atualiza as posições e o tempo estimado da fila.
  4. O **Atendente** avalia: *Paciente compareceu ao consultório?*
     - *Sim*: o fluxo se encerra e a baixa acontece no [Fluxo 5](#25-fluxo-5--gerenciamento-da-fila-e-baixa-atendente).
     - *Não*: o **Atendente** registra a ausência, o **Sistema** altera o status para *"Ausente"*, retira o paciente da contagem ativa e recalcula as posições e o tempo estimado.

<p align="center">
  <img src="diagramas/diagramas-vezcerta/06-chamar-proximo-e-registrar-ausencia.png" width="75%" alt="Diagrama de Atividades - Chamar Próximo e Registrar Ausência" />
</p>

---

### 2.7 Fluxo 7 — Pausar e Retomar a Fila (Atendente)
Permite interromper temporariamente a fila de um consultório e retomá-la depois, mantendo as estimativas de espera coerentes para os pacientes:

- **Raias**: `Atendente` e `Sistema`
- **Sequência de Ações**:
  1. O **Atendente** acessa a tela de controle da fila do consultório e o **Sistema** verifica se a fila está ativa.
  2. *Fila ativa (pausar)*: o **Atendente** clica em *"Pausar fila"*. O **Sistema** altera o status do consultório para *"Em Pausa"*, congela o cronômetro da estimativa de tempo, exibe o aviso *"Fila pausada"* no app dos pacientes da fila e bloqueia o botão *"Chamar Próximo"*.
  3. *Fila em pausa (retomar)*: o **Atendente** clica em *"Retomar fila"*. O **Sistema** altera o status do consultório para *"Ativo"*, retoma o cronômetro e recalcula as estimativas, remove o aviso *"Fila pausada"* e libera o botão *"Chamar Próximo"*.

<p align="center">
  <img src="diagramas/diagramas-vezcerta/07-pausar-e-retomar-a-fila.png" width="75%" alt="Diagrama de Atividades - Pausar e Retomar a Fila" />
</p>

---

### 2.8 Fluxo 8 — Alterar Prioridade (Atendente)
Permite ao atendente alterar a prioridade de um paciente que já está na fila, exigindo sempre a justificativa para fins de auditoria:

- **Raias**: `Atendente` e `Sistema`
- **Sequência de Ações**:
  1. O **Atendente** acessa a tela da fila, seleciona o paciente e escolhe *"alterar prioridade"*.
  2. O **Sistema** exibe as prioridades e os motivos disponíveis.
  3. O **Atendente** seleciona a prioridade e informa o motivo.
  4. O **Sistema** verifica se o motivo foi informado:
     - *Não informado*: exibe o erro *"informe o motivo"* e o **Atendente** retorna à seleção da prioridade.
     - *Informado*: salva a nova prioridade e registra o motivo (auditoria).
  5. O **Sistema** reordena a fila, recalcula as posições e notifica o paciente sobre a posição alterada, utilizando um motivo genérico.
  6. O **Atendente** visualiza a fila atualizada.

<p align="center">
  <img src="diagramas/diagramas-vezcerta/08-alterar-prioridade.png" width="75%" alt="Diagrama de Atividades - Alterar Prioridade" />
</p>

---

[⬅ Voltar ao README Principal](../README.md)
