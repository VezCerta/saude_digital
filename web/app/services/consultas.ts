import {
  API_URL,
  formatarHoraChegada,
  obterCabecalhos,
  obterFilasMock,
  validarIdNumerico,
} from "@/services/fila";
import type {
  ConsultaAgendada,
  DadosConsulta,
  DadosPaciente,
  NovaConsulta,
  StatusConsulta,
} from "@/types/consulta";
import type { Profissional } from "@/types/fila";
import { apenasDigitos } from "@/utils/mascaras";

export type {
  ConsultaAgendada,
  DadosConsulta,
  DadosPaciente,
  NovaConsulta,
  StatusConsulta,
};

export const PACIENTE_VAZIO: DadosPaciente = {
  nome: "",
  cpf: "",
  cartaoSus: "",
  telefone: "",
  dataNascimento: "",
  cep: "",
  endereco: "",
};

export const CONSULTA_VAZIA: DadosConsulta = {
  especialidade: "",
  profissionalId: "",
  data: "",
  horario: "",
  prioridade: "",
};

export const PRIORIDADES: string[] = ["Normal", "Preferencial"];

const ROTULOS_STATUS: Record<StatusConsulta, string> = {
  AGUARDANDO: "Aguardando",
  EM_TRIAGEM: "Em triagem",
  EM_ATENDIMENTO: "Em atendimento",
  FINALIZADO: "Finalizado",
  CANCELADO: "Cancelado",
};

interface BackendConsulta {
  id: number;
  status: StatusConsulta;
  horario?: string;
  paciente?: {
    nome?: string;
    cpf?: string;
  };
  profissional?: {
    id: number;
    nome: string;
  } | null;
}

interface BackendPaciente {
  id: number;
  nome: string;
  identificador: string;
}

export function rotuloStatusConsulta(status: StatusConsulta): string {
  return ROTULOS_STATUS[status] ?? status;
}

export function listarProfissionais(): Profissional[] {
  return obterFilasMock().map((fila) => fila.profissional);
}

export function listarEspecialidades(profissionais: Profissional[]): string[] {
  return Array.from(new Set(profissionais.map((p) => p.especialidade)));
}

export function pacienteCompleto(paciente: DadosPaciente): boolean {
  const telefone = apenasDigitos(paciente.telefone).length;

  return (
    paciente.nome.trim() !== "" &&
    apenasDigitos(paciente.cpf).length === 11 &&
    apenasDigitos(paciente.cartaoSus).length === 15 &&
    (telefone === 10 || telefone === 11) &&
    paciente.dataNascimento !== "" &&
    apenasDigitos(paciente.cep).length === 8 &&
    paciente.endereco.trim() !== ""
  );
}

export function consultaCompleta(consulta: DadosConsulta): boolean {
  return Object.values(consulta).every((valor) => valor.trim() !== "");
}

export async function listarConsultas(
  profissionalId?: string,
  data?: string,
): Promise<ConsultaAgendada[]> {
  const params = new URLSearchParams();
  if (profissionalId) {
    params.set("profissionalId", String(validarIdNumerico(profissionalId)));
  }
  if (data) {
    params.set("data", data);
  }

  const query = params.toString();
  const url = query
    ? `${API_URL}/consultas?${query}`
    : `${API_URL}/consultas`;

  const resposta = await fetch(url, { headers: obterCabecalhos() });
  if (!resposta.ok) {
    throw new Error("Erro ao consultar agendamentos");
  }

  const dados: BackendConsulta[] = await resposta.json();
  return dados.map((item) => ({
    id: String(item.id),
    status: item.status,
    horario: formatarHoraChegada(item.horario),
    pacienteNome: item.paciente?.nome || "Paciente",
    pacienteCpf: item.paciente?.cpf || "",
    profissionalId: item.profissional ? String(item.profissional.id) : null,
    profissionalNome: item.profissional ? item.profissional.nome : null,
  }));
}

async function buscarOuCriarPaciente(paciente: DadosPaciente): Promise<number> {
  const cpfDigitos = apenasDigitos(paciente.cpf);
  const resBusca = await fetch(
    `${API_URL}/pacientes?busca=${encodeURIComponent(cpfDigitos)}`,
    { headers: obterCabecalhos() },
  );

  if (resBusca.ok) {
    const existentes: BackendPaciente[] = await resBusca.json();
    const encontrado = existentes.find(
      (item) => apenasDigitos(item.identificador) === cpfDigitos,
    );
    if (encontrado) {
      return encontrado.id;
    }
  }

  const resCriacao = await fetch(`${API_URL}/pacientes`, {
    method: "POST",
    headers: obterCabecalhos(),
    body: JSON.stringify({
      nome: paciente.nome.trim(),
      identificador: cpfDigitos,
      telefone: apenasDigitos(paciente.telefone),
      dataNascimento: paciente.dataNascimento,
      endereco: paciente.endereco.trim(),
    }),
  });

  if (!resCriacao.ok) {
    throw new Error("Erro ao cadastrar paciente");
  }

  const criado: BackendPaciente = await resCriacao.json();
  return criado.id;
}

export async function registrarConsulta(dados: NovaConsulta): Promise<void> {
  const profissionalId = validarIdNumerico(dados.consulta.profissionalId);
  const pacienteId = await buscarOuCriarPaciente(dados.paciente);

  const resposta = await fetch(`${API_URL}/consultas`, {
    method: "POST",
    headers: obterCabecalhos(),
    body: JSON.stringify({
      pacienteId,
      profissionalId,
    }),
  });

  if (!resposta.ok) {
    throw new Error("Erro ao cadastrar consulta");
  }
}