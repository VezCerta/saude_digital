import type {
  ChamadaAtiva,
  FilaProfissional,
  PacienteNaFila,
  Profissional,
} from "@/types/fila";

export type {
  ChamadaAtiva,
  FilaProfissional,
  PacienteNaFila,
  Profissional,
};

export const SOLICITACOES_PENDENTES_MOCK = 0;

interface BackendProfissional {
  id: number;
  nome: string;
  cargo: string;
  registroProfissional?: string | null;
}

interface BackendAtendimento {
  id: number;
  senha: string;
  status: string;
  dataHoraChegada?: string;
  posicao?: number;
  paciente?: {
    id: number;
    nome: string;
    identificador?: string;
  };
  profissional?: BackendProfissional;
}

const API_URL = import.meta.env.VITE_API_URL || "http://localhost:3000";

function obterCabecalhos(): HeadersInit {
  const token =
    (typeof localStorage !== "undefined" && localStorage.getItem("token")) ||
    "";
  return {
    "Content-Type": "application/json",
    Authorization: `Bearer ${token}`,
  };
}

export function normalizarTexto(texto: string): string {
  return texto
    .normalize("NFD")
    .replace(/[\u0300-\u036f]/g, "")
    .toLowerCase();
}

export function numerarPosicoes(
  pacientes: {
    id: string;
    nome: string;
    chegada?: string;
    prioridade?: string;
  }[],
): PacienteNaFila[] {
  return pacientes.map((paciente, indice) => ({
    id: paciente.id,
    nome: paciente.nome,
    posicao: indice + 1,
    chegada: paciente.chegada ?? "08:00",
    prioridade: paciente.prioridade ?? "Normal",
  }));
}

export function obterFilasMock(): FilaProfissional[] {
  return [];
}

export function filtrarFilas(
  filas: FilaProfissional[],
  termo: string,
): FilaProfissional[] {
  const busca = normalizarTexto(termo.trim());
  if (!busca) return filas;

  return filas.flatMap((fila) => {
    const profissionalCombina = normalizarTexto(
      `${fila.profissional.nome} ${fila.profissional.especialidade}`,
    ).includes(busca);
    if (profissionalCombina) return [fila];

    const pacientes = fila.pacientes.filter((paciente) =>
      normalizarTexto(paciente.nome).includes(busca),
    );
    const chamadaCombina = fila.emChamada
      ? normalizarTexto(fila.emChamada.paciente.nome).includes(busca)
      : false;

    return pacientes.length > 0 || chamadaCombina
      ? [{ ...fila, pacientes }]
      : [];
  });
}

export async function obterProfissionais(): Promise<Profissional[]> {
  const resposta = await fetch(`${API_URL}/fila/profissionais`, {
    headers: obterCabecalhos(),
  });
  if (!resposta.ok) {
    throw new Error("Erro ao consultar profissionais");
  }
  const dados: BackendProfissional[] = await resposta.json();
  return dados.map((item) => ({
    id: String(item.id),
    nome: item.nome,
    especialidade: item.cargo || "Geral",
    consultorio: `Consultório ${item.id}`,
  }));
}

export async function obterFilas(): Promise<FilaProfissional[]> {
  const [resProfissionais, resAtendimentos] = await Promise.all([
    fetch(`${API_URL}/fila/profissionais`, { headers: obterCabecalhos() }),
    fetch(`${API_URL}/fila`, { headers: obterCabecalhos() }),
  ]);

  if (!resProfissionais.ok || !resAtendimentos.ok) {
    throw new Error("Erro ao consultar dados da fila");
  }

  const profissionais: BackendProfissional[] = await resProfissionais.json();
  const atendimentos: BackendAtendimento[] = await resAtendimentos.json();

  return profissionais.map((prof) => {
    const atendimentosDoProfissional = atendimentos.filter(
      (atendimento) =>
        atendimento.profissional &&
        Number(atendimento.profissional.id) === Number(prof.id),
    );

    const emAtendimento = atendimentosDoProfissional.find(
      (item) => item.status === "EM_ATENDIMENTO",
    );

    const aguardando = atendimentosDoProfissional.filter(
      (item) => item.status !== "EM_ATENDIMENTO",
    );

    return {
      profissional: {
        id: String(prof.id),
        nome: prof.nome,
        especialidade: prof.cargo || "Geral",
        consultorio: `Consultório ${prof.id}`,
      },
      pausada: false,
      emChamada: emAtendimento
        ? {
            paciente: {
              id: String(emAtendimento.id),
              nome: emAtendimento.paciente?.nome || "Paciente",
              posicao: 0,
              chegada: emAtendimento.dataHoraChegada
                ? new Date(emAtendimento.dataHoraChegada).toLocaleTimeString(
                    [],
                    { hour: "2-digit", minute: "2-digit" },
                  )
                : "08:00",
              prioridade: "Normal",
            },
            horarioChamada: "00:01",
            consultorio: `Consultório ${prof.id}`,
            emAtendimento: true,
          }
        : null,
      pacientes: aguardando.map((item, indice) => ({
        id: String(item.id),
        nome: item.paciente?.nome || "Paciente",
        posicao: item.posicao || indice + 1,
        chegada: item.dataHoraChegada
          ? new Date(item.dataHoraChegada).toLocaleTimeString([], {
              hour: "2-digit",
              minute: "2-digit",
            })
          : "08:00",
        prioridade: "Normal",
      })),
    };
  });
}

export async function atualizarStatusPaciente(
  id: string | number,
  status: string,
): Promise<void> {
  const idNumerico =
    typeof id === "string" ? parseInt(id.replace(/\D/g, ""), 10) : id;
  const resposta = await fetch(`${API_URL}/fila/${idNumerico}/status`, {
    method: "PATCH",
    headers: obterCabecalhos(),
    body: JSON.stringify({ status }),
  });
  if (!resposta.ok) {
    throw new Error("Erro ao atualizar status");
  }
}

export async function removerPacienteDaFila(
  id: string | number,
): Promise<void> {
  const idNumerico =
    typeof id === "string" ? parseInt(id.replace(/\D/g, ""), 10) : id;
  const resposta = await fetch(`${API_URL}/fila/${idNumerico}/remover`, {
    method: "PATCH",
    headers: obterCabecalhos(),
  });
  if (!resposta.ok) {
    throw new Error("Erro ao remover da fila");
  }
}