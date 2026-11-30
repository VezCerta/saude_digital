import {
  BadRequestException,
  ConflictException,
  Injectable,
  NotFoundException,
} from '@nestjs/common';
import { InjectRepository } from '@nestjs/typeorm';
import { Between, Not, Repository } from 'typeorm';

import {
  Atendimento,
  PrioridadeAtendimento,
  StatusAtendimento,
} from '../entities/atendimento.entity.js';
import { Paciente } from '../entities/paciente.entity.js';
import { Profissional } from '../entities/profissional.entity.js';

// Horários de atendimento: 08:00 às 12:00 e 14:00 às 18:00, de 30 em 30 minutos
const HORARIOS = [
  '08:00',
  '08:30',
  '09:00',
  '09:30',
  '10:00',
  '10:30',
  '11:00',
  '11:30',
  '14:00',
  '14:30',
  '15:00',
  '15:30',
  '16:00',
  '16:30',
  '17:00',
  '17:30',
];

function paraMinutos(horario: string) {
  const [horas, minutos] = horario.split(':').map(Number);
  return horas * 60 + minutos;
}

// Minutos do dia no fuso -03:00 (Quixeramobim não tem horário de verão)
function minutosLocais(data: Date) {
  return (data.getUTCHours() * 60 + data.getUTCMinutes() - 180 + 1440) % 1440;
}

@Injectable()
export class ConsultasService {
  constructor(
    @InjectRepository(Atendimento)
    private readonly atendimentoRepository: Repository<Atendimento>,

    @InjectRepository(Paciente)
    private readonly pacienteRepository: Repository<Paciente>,

    @InjectRepository(Profissional)
    private readonly profissionalRepository: Repository<Profissional>,
  ) {}

  // Lista as consultas do dia (data no formato AAAA-MM-DD; padrão: hoje)
  async listar(profissionalId?: number, data?: string) {
    const dia =
      data ??
      new Date().toLocaleDateString('en-CA', { timeZone: 'America/Fortaleza' });

    const inicio = new Date(`${dia}T00:00:00-03:00`);
    const fim = new Date(`${dia}T23:59:59.999-03:00`);

    const atendimentos = await this.atendimentoRepository.find({
      where: {
        status: Not(StatusAtendimento.CANCELADO),
        dataHoraChegada: Between(inicio, fim),
        ...(profissionalId ? { profissional: { id: profissionalId } } : {}),
      },
      relations: { paciente: true, profissional: true },
      order: { dataHoraChegada: 'ASC' },
    });

    return atendimentos.map((atendimento) => ({
      id: atendimento.id,
      status: atendimento.status,
      horario: atendimento.dataHoraChegada,
      paciente: {
        nome: atendimento.paciente?.nome,
        cpf: atendimento.paciente?.identificador,
      },
      profissional: atendimento.profissional
        ? {
            id: atendimento.profissional.id,
            nome: atendimento.profissional.nome,
          }
        : null,
    }));
  }

  private validarPrioridade(valor?: string) {
    if (valor === undefined || valor === null || valor === '') {
      return PrioridadeAtendimento.NORMAL;
    }

    if (!Object.values(PrioridadeAtendimento).includes(valor as never)) {
      throw new BadRequestException('Prioridade inválida');
    }

    return valor as PrioridadeAtendimento;
  }

  private montarDataHora(data?: string, horario?: string) {
    if (!data && !horario) {
      return null;
    }

    if (!data || !horario) {
      throw new BadRequestException('Informe a data e o horário juntos');
    }

    if (
      !/^\d{4}-\d{2}-\d{2}$/.test(data) ||
      !/^([01]\d|2[0-3]):[0-5]\d$/.test(horario)
    ) {
      throw new BadRequestException('Data ou horário inválido');
    }

    const dataHora = new Date(`${data}T${horario}:00-03:00`);

    if (Number.isNaN(dataHora.getTime())) {
      throw new BadRequestException('Data ou horário inválido');
    }

    return dataHora;
  }

  // Horários livres de um profissional em um dia (padrão: hoje)
  async listarHorarios(profissionalId: number, data?: string) {
    const dia =
      data ??
      new Date().toLocaleDateString('en-CA', { timeZone: 'America/Fortaleza' });

    if (!/^\d{4}-\d{2}-\d{2}$/.test(dia)) {
      throw new BadRequestException('Data inválida');
    }

    const inicio = new Date(`${dia}T00:00:00-03:00`);
    const fim = new Date(`${dia}T23:59:59.999-03:00`);

    const ocupados = await this.atendimentoRepository.find({
      where: {
        status: Not(StatusAtendimento.CANCELADO),
        profissional: { id: profissionalId },
        dataHoraChegada: Between(inicio, fim),
      },
    });

    const minutosOcupados = new Set(
      ocupados.map((atendimento) => minutosLocais(atendimento.dataHoraChegada)),
    );
    const agora = Date.now();

    const horarios = HORARIOS.filter(
      (horario) =>
        !minutosOcupados.has(paraMinutos(horario)) &&
        new Date(`${dia}T${horario}:00-03:00`).getTime() > agora,
    );

    return { data: dia, profissionalId, horarios };
  }

  // Cadastra uma nova consulta (cria um atendimento com senha automática)
  async criar(dados: {
    pacienteId: number;
    profissionalId: number;
    prioridade?: string;
    data?: string;
    horario?: string;
  }) {
    const prioridade = this.validarPrioridade(dados.prioridade);
    const dataHora = this.montarDataHora(dados.data, dados.horario);

    const paciente = await this.pacienteRepository.findOne({
      where: { id: dados.pacienteId },
    });

    if (!paciente) {
      throw new NotFoundException('Paciente não encontrado');
    }

    const profissional = await this.profissionalRepository.findOne({
      where: { id: dados.profissionalId },
    });

    if (!profissional) {
      throw new NotFoundException('Profissional não encontrado');
    }

    if (dataHora) {
      const ocupado = await this.atendimentoRepository.findOne({
        where: {
          profissional: { id: dados.profissionalId },
          dataHoraChegada: dataHora,
          status: Not(StatusAtendimento.CANCELADO),
        },
      });

      if (ocupado) {
        throw new ConflictException(
          'Horário indisponível para este profissional',
        );
      }
    }

    const atendimento = this.atendimentoRepository.create({
      paciente,
      profissional,
      prioridade,
      senha: `C${Date.now().toString().slice(-9)}`,
      status: StatusAtendimento.AGUARDANDO,
      ...(dataHora ? { dataHoraChegada: dataHora } : {}),
    });

    return this.atendimentoRepository.save(atendimento);
  }
}
