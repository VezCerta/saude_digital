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

export const SOLICITACOES_PENDENTES_MOCK = 2;

interface PacienteBase {
  id: string;
  nome: string;
  chegada: string;
  prioridade: string;
}

interface FilaBase {
  profissional: Profissional;
  emChamada?: {
    paciente: PacienteBase;
    horarioChamada: string;
    consultorio: string;
  } | null;
  pacientes: PacienteBase[];
}

const filasMockBase: FilaBase[] = [
  {
    profissional: {
      id: "ricardo-mendes",
      nome: "Dr. Ricardo Mendes",
      especialidade: "Clínico geral",
      consultorio: "Consultório 2",
    },
    emChamada: {
      paciente: {
        id: "p-100",
        nome: "Beatriz Souza Oliveira",
        chegada: "08:05",
        prioridade: "Normal",
      },
      horarioChamada: "00:42",
      consultorio: "Consultório 2",
    },
    pacientes: [
      {
        id: "p-101",
        nome: "Carlos Roberto Pereira",
        chegada: "08:12",
        prioridade: "Idoso 60+",
      },
      {
        id: "p-102",
        nome: "Ana Souza Matias",
        chegada: "08:20",
        prioridade: "Normal",
      },
      {
        id: "p-103",
        nome: "Guilherme Nunes",
        chegada: "08:25",
        prioridade: "Normal",
      },
      {
        id: "p-104",
        nome: "Mariana Costa",
        chegada: "08:32",
        prioridade: "Gestante",
      },
    ],
  },
  {
    profissional: {
      id: "luiza-freitas",
      nome: "Dra. Luiza Freitas",
      especialidade: "Pediatria",
      consultorio: "Consultório 1",
    },
    emChamada: {
      paciente: {
        id: "p-200",
        nome: "Sabrina Oliveira",
        chegada: "07:55",
        prioridade: "Normal",
      },
      horarioChamada: "01:15",
      consultorio: "Consultório 1",
    },
    pacientes: [
      {
        id: "p-201",
        nome: "Antônio Carlos",
        chegada: "08:10",
        prioridade: "Idoso 60+",
      },
      {
        id: "p-202",
        nome: "Ricardo Felipe",
        chegada: "08:18",
        prioridade: "Normal",
      },
      {
        id: "p-203",
        nome: "Karla Santos de Oliveira",
        chegada: "08:30",
        prioridade: "Normal",
      },
      {
        id: "p-204",
        nome: "Maria Helena Marques",
        chegada: "08:40",
        prioridade: "Idoso 60+",
      },
    ],
  },
];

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
  return filasMockBase.map((fila) => ({
    profissional: { ...fila.profissional },
    pausada: false,
    emChamada: fila.emChamada
      ? {
          paciente: {
            ...fila.emChamada.paciente,
            posicao: 0,
          },
          horarioChamada: fila.emChamada.horarioChamada,
          consultorio: fila.emChamada.consultorio,
        }
      : null,
    pacientes: numerarPosicoes(fila.pacientes),
  }));
}

export function normalizarTexto(texto: string): string {
  return texto
    .normalize("NFD")
    .replace(/[\u0300-\u036f]/g, "")
    .toLowerCase();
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

export const API_URL =
  import.meta.env.VITE_API_URL ||
  (import.meta.env.MODE === "development" ? "http://localhost:3000" : "");

function obterTokenAutenticacao(): string | null {
  const tokenLocal =
    typeof localStorage !== "undefined" ? localStorage.getItem("token") : null;
  if (tokenLocal) return tokenLocal;
  return typeof sessionStorage !== "undefined"
    ? sessionStorage.getItem("token")
    : null;
}

export function obterCabecalhos(): HeadersInit {
  const token = obterTokenAutenticacao();
  const headers: Record<string, string> = {
    "Content-Type": "application/json",
  };
  if (token) {
    headers.Authorization = `Bearer ${token}`;
  }
  return headers;
}

export function formatarHoraChegada(dataHora?: string): string {
  if (!dataHora) return "08:00";
  const data = new Date(dataHora);
  if (Number.isNaN(data.getTime())) return "08:00";
  return data.toLocaleTimeString([], {
    hour: "2-digit",
    minute: "2-digit",
  });
}

export function validarIdNumerico(id: string | number): number {
  const idStr = String(id).trim();
  if (!/^\d+$/.test(idStr)) {
    throw new Error(`ID de atendimento inválido: ${id}`);
  }
  const idNumerico = Number.parseInt(idStr, 10);
  if (idNumerico <= 0) {
    throw new Error(`ID de atendimento inválido: ${id}`);
  }
  return idNumerico;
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

  if (!Array.isArray(profissionais) || profissionais.length === 0) {
    return [];
  }

  return profissionais.map((prof) => {
    const atendimentosDoProfissional = atendimentos.filter(
      (atendimento) =>
        atendimento.profissional &&
        Number(atendimento.profissional.id) === Number(prof.id),
    );

    const emAtendimento = atendimentosDoProfissional.find(
      (item) => item.status === "EM_ATENDIMENTO" || item.status === "CHAMANDO",
    );

    const aguardando = atendimentosDoProfissional.filter(
      (item) => item.status === "AGUARDANDO" || item.status === "EM_TRIAGEM",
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
              chegada: formatarHoraChegada(emAtendimento.dataHoraChegada),
              prioridade: "Normal",
            },
            horarioChamada: "00:01",
            consultorio: `Consultório ${prof.id}`,
            emAtendimento: emAtendimento.status === "EM_ATENDIMENTO",
          }
        : null,
      pacientes: aguardando.map((item, indice) => ({
        id: String(item.id),
        nome: item.paciente?.nome || "Paciente",
        posicao: item.posicao || indice + 1,
        chegada: formatarHoraChegada(item.dataHoraChegada),
        prioridade: "Normal",
      })),
    };
  });
}

export async function atualizarStatusPaciente(
  id: string | number,
  status: string,
): Promise<void> {
  const idNumerico = validarIdNumerico(id);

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
  const idNumerico = validarIdNumerico(id);

  const resposta = await fetch(`${API_URL}/fila/${idNumerico}/remover`, {
    method: "PATCH",
    headers: obterCabecalhos(),
  });
  if (!resposta.ok) {
    throw new Error("Erro ao remover da fila");
  }
}