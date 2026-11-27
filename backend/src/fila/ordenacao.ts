import {
  PrioridadeAtendimento,
  StatusAtendimento,
} from '../entities/atendimento.entity.js';

type ItemDaFila = {
  status?: StatusAtendimento;
  prioridade?: PrioridadeAtendimento | null;
  chamadoEm?: Date | null;
};

const PESO_PRIORIDADE: Record<PrioridadeAtendimento, number> = {
  [PrioridadeAtendimento.URGENTE]: 1,
  [PrioridadeAtendimento.PREFERENCIAL]: 2,
  [PrioridadeAtendimento.NORMAL]: 3,
};

function peso(item: ItemDaFila) {
  // Quem já foi chamado ou está sendo atendido continua no topo, sem ser ultrapassado
  if (
    item.chamadoEm ||
    item.status === StatusAtendimento.EM_ATENDIMENTO ||
    item.status === StatusAtendimento.EM_TRIAGEM
  ) {
    return 0;
  }

  return PESO_PRIORIDADE[item.prioridade ?? PrioridadeAtendimento.NORMAL] ?? 3;
}

// Ordena por prioridade; em empate mantém a ordem recebida (hora de chegada).
// A lista deve chegar do banco já ordenada por data_hora_chegada.
export function ordenarFila<T extends ItemDaFila>(itens: T[]): T[] {
  return [...itens].sort((a, b) => peso(a) - peso(b));
}

// Fim do dia de hoje em Quixeramobim (-03:00): consultas agendadas para dias
// futuros só entram na fila quando o dia chega.
export function fimDoDiaHoje(): Date {
  const dia = new Date().toLocaleDateString('en-CA', {
    timeZone: 'America/Fortaleza',
  });

  return new Date(`${dia}T23:59:59.999-03:00`);
}

export const TEMPO_MEDIO_PADRAO_MINUTOS = 15;

// RF004: estimativa de espera = pessoas à frente x tempo médio do profissional
export function estimarEsperaMinutos(
  posicao: number,
  tempoMedioMinutos?: number | null,
): number {
  const tempo =
    tempoMedioMinutos && tempoMedioMinutos > 0
      ? tempoMedioMinutos
      : TEMPO_MEDIO_PADRAO_MINUTOS;

  return Math.max(0, posicao - 1) * tempo;
}
