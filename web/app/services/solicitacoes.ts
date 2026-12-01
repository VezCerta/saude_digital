/**
 * Solicitações de saída da fila: pedidos feitos pelos pacientes (no app) que o
 * atendente aceita pela web. Os dados vêm do backend (rotas
 * `/solicitacoes-saida`), com o mesmo padrão de `fila.ts` e `consultas.ts`.
 */

import { ApiError } from "@/services/api";
import {
  API_URL,
  obterCabecalhos,
  validarIdNumerico,
} from "@/services/fila";
import { mascararCpf } from "@/utils/mascaras";
import type { SolicitacaoSaida } from "@/types/solicitacao";

export type { SolicitacaoSaida };

/** Formato devolvido por `GET /solicitacoes-saida`. */
interface SolicitacaoBackend {
  id: number;
  status: string;
  horarioSolicitacao?: string;
  atendimentoId: number;
  paciente?: { nome?: string; cpf?: string };
  profissional?: { id: number; nome: string } | null;
}

/** Transforma a data/hora (ISO) em hh:mm, no horário local de quem está vendo. */
function formatarHorario(dataHora?: string): string {
  if (!dataHora) return "--:--";
  const data = new Date(dataHora);
  if (Number.isNaN(data.getTime())) return "--:--";
  const horas = String(data.getHours()).padStart(2, "0");
  const minutos = String(data.getMinutes()).padStart(2, "0");
  return `${horas}:${minutos}`;
}

/** Converte o formato do backend para o que a tela usa. */
function paraSolicitacao(item: SolicitacaoBackend): SolicitacaoSaida {
  return {
    id: String(item.id),
    nome: item.paciente?.nome ?? "",
    cpf: mascararCpf(item.paciente?.cpf ?? ""),
    horario: formatarHorario(item.horarioSolicitacao),
    profissionalId: item.profissional ? String(item.profissional.id) : "",
  };
}

async function requisitar(
  caminho: string,
  metodo: "GET" | "PATCH",
): Promise<Response> {
  const resposta = await fetch(`${API_URL}${caminho}`, {
    method: metodo,
    headers: obterCabecalhos(),
  });
  if (!resposta.ok) {
    throw new ApiError(
      resposta.status,
      `Erro na requisição de solicitações de saída (${resposta.status})`,
    );
  }
  return resposta;
}

/** Solicitações de saída pendentes, da mais antiga para a mais recente. */
export async function listarSolicitacoes(): Promise<SolicitacaoSaida[]> {
  const resposta = await requisitar("/solicitacoes-saida", "GET");
  const dados: unknown = await resposta.json();
  if (!Array.isArray(dados)) return [];
  return (dados as SolicitacaoBackend[]).map(paraSolicitacao);
}

/** Aceita o pedido: o paciente sai da fila e o pedido deixa de ser pendente. */
export async function aceitarSolicitacao(id: string): Promise<void> {
  const idNumerico = validarIdNumerico(id);
  await requisitar(`/solicitacoes-saida/${idNumerico}/aceitar`, "PATCH");
}

/** Solicitações de um profissional, da mais antiga para a mais recente. */
export function solicitacoesDoProfissional(
  solicitacoes: SolicitacaoSaida[],
  profissionalId: string,
): SolicitacaoSaida[] {
  return solicitacoes
    .filter((solicitacao) => solicitacao.profissionalId === profissionalId)
    .sort((a, b) => a.horario.localeCompare(b.horario));
}
