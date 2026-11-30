-- RF003 prioridade, ausência, RF008 chamar próximo / pausar fila e consultório.
-- Rodar no banco ANTES de publicar o código novo no Render.
ALTER TABLE atendimentos
  ADD COLUMN IF NOT EXISTS prioridade varchar(15) NOT NULL DEFAULT 'NORMAL',
  ADD COLUMN IF NOT EXISTS ausente boolean NOT NULL DEFAULT false,
  ADD COLUMN IF NOT EXISTS chamado_em timestamp NULL;

ALTER TABLE profissionais
  ADD COLUMN IF NOT EXISTS fila_pausada boolean NOT NULL DEFAULT false,
  ADD COLUMN IF NOT EXISTS consultorio varchar(30) NULL;

-- Consultório de cada profissional (ajuste conforme a UBS)
UPDATE profissionais SET consultorio = '2' WHERE id = 1 AND consultorio IS NULL;
UPDATE profissionais SET consultorio = '1' WHERE id = 2 AND consultorio IS NULL;
UPDATE profissionais SET consultorio = '3' WHERE id = 3 AND consultorio IS NULL;
UPDATE profissionais SET consultorio = '4' WHERE id = 4 AND consultorio IS NULL;
