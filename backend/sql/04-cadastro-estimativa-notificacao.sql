-- Cadastro pelo app (Cartão SUS e CEP), token de notificação (FCM) e
-- tempo médio de atendimento (estimativa de espera). Pode rodar mais de uma vez.
ALTER TABLE pacientes
  ADD COLUMN IF NOT EXISTS cartao_sus varchar(15) NULL,
  ADD COLUMN IF NOT EXISTS cep varchar(8) NULL,
  ADD COLUMN IF NOT EXISTS fcm_token varchar(255) NULL;

CREATE UNIQUE INDEX IF NOT EXISTS uq_pacientes_cartao_sus
  ON pacientes (cartao_sus) WHERE cartao_sus IS NOT NULL;

ALTER TABLE profissionais
  ADD COLUMN IF NOT EXISTS tempo_medio_minutos integer NOT NULL DEFAULT 15;
