import {
  BadRequestException,
  ConflictException,
  Injectable,
  NotFoundException,
  Optional,
} from '@nestjs/common';
import { InjectRepository } from '@nestjs/typeorm';
import { IsNull, LessThanOrEqual, Repository, In } from 'typeorm';

import {
  Atendimento,
  PrioridadeAtendimento,
  StatusAtendimento,
} from '../entities/atendimento.entity.js';
import { Paciente } from '../entities/paciente.entity.js';
import { Profissional } from '../entities/profissional.entity.js';
import { semAcento } from '../comum/texto.js';
import { NotificacaoService } from '../notificacoes/notificacao.service.js';
import {
  estimarEsperaMinutos,
  fimDoDiaHoje,
  ordenarFila,
} from './ordenacao.js';

const STATUS_NA_FILA = [
  StatusAtendimento.AGUARDANDO,
  StatusAtendimento.EM_TRIAGEM,
  StatusAtendimento.EM_ATENDIMENTO,
];

@Injectable()
export class FilaService {
  constructor(
    @InjectRepository(Atendimento)
    private readonly atendimentoRepository: Repository<Atendimento>,

    @InjectRepository(Paciente)
    private readonly pacienteRepository: Repository<Paciente>,

    @InjectRepository(Profissional)
    private readonly profissionalRepository: Repository<Profissional>,

    @Optional()
    private readonly notificacao?: NotificacaoService,
  ) {}

  // Lista os profissionais (abas da tela de fila)
  async listarProfissionais() {
    return this.profissionalRepository.find({ order: { id: 'ASC' } });
  }

  // Lista a fila, com posição, filtro por profissional e busca
  async listarFila(profissionalId?: number, busca?: string) {
    const atendimentos = await this.atendimentoRepository.find({
      where: {
        status: In([
          StatusAtendimento.AGUARDANDO,
          StatusAtendimento.EM_TRIAGEM,
          StatusAtendimento.EM_ATENDIMENTO,
        ]),
        dataHoraChegada: LessThanOrEqual(fimDoDiaHoje()),
        ...(profissionalId ? { profissional: { id: profissionalId } } : {}),
      },
      relations: { paciente: true, profissional: true },
      order: { dataHoraChegada: 'ASC' },
    });

    // A posição é calculada antes da busca, para não mudar com o filtro
    const comPosicao = ordenarFila(atendimentos).map((atendimento, indice) => ({
      ...atendimento,
      posicao: indice + 1,
      estimativaMinutos: estimarEsperaMinutos(
        indice + 1,
        atendimento.profissional?.tempoMedioMinutos,
      ),
    }));

    if (!busca) {
      return comPosicao;
    }

    const termo = semAcento(busca);
    return comPosicao.filter(
      (item) =>
        semAcento(item.paciente?.nome).includes(termo) ||
        semAcento(item.profissional?.nome).includes(termo),
    );
  }

  // Busca um atendimento pelo ID
  async buscarAtendimento(id: number) {
    const atendimento = await this.atendimentoRepository.findOne({
      where: { id },
      relations: { paciente: true, profissional: true },
    });

    if (!atendimento) {
      throw new NotFoundException('Atendimento não encontrado');
    }

    return atendimento;
  }

  // Atualiza o status de um atendimento
  async atualizarStatus(id: number, status: StatusAtendimento) {
    const atendimento = await this.buscarAtendimento(id);

    atendimento.status = status;

    return this.atendimentoRepository.save(atendimento);
  }

  // "Remover paciente": marca como CANCELADO e não apaga o registro
  async removerDaFila(id: number) {
    return this.atualizarStatus(id, StatusAtendimento.CANCELADO);
  }

  private async buscarProfissional(id: number) {
    const profissional = await this.profissionalRepository.findOne({
      where: { id },
    });

    if (!profissional) {
      throw new NotFoundException('Profissional não encontrado');
    }

    return profissional;
  }

  // RF003: altera a prioridade de quem está na fila
  async definirPrioridade(id: number, prioridade: PrioridadeAtendimento) {
    const atendimento = await this.buscarAtendimento(id);

    if (!STATUS_NA_FILA.includes(atendimento.status)) {
      throw new BadRequestException(
        'Só é possível alterar a prioridade de quem está na fila',
      );
    }

    atendimento.prioridade = prioridade;

    return this.atendimentoRepository.save(atendimento);
  }

  // Registra que o paciente chamado não compareceu: sai da fila como ausente
  async registrarAusencia(id: number) {
    const atendimento = await this.buscarAtendimento(id);

    if (!STATUS_NA_FILA.includes(atendimento.status)) {
      throw new BadRequestException(
        'Só é possível registrar ausência de quem está na fila',
      );
    }

    atendimento.ausente = true;
    atendimento.status = StatusAtendimento.CANCELADO;

    return this.atendimentoRepository.save(atendimento);
  }

  // RF008: pausa a fila de um profissional (não é possível chamar o próximo)
  async pausarFila(profissionalId: number) {
    const profissional = await this.buscarProfissional(profissionalId);

    profissional.filaPausada = true;

    return this.profissionalRepository.save(profissional);
  }

  // RF008: retoma a fila de um profissional
  async retomarFila(profissionalId: number) {
    const profissional = await this.buscarProfissional(profissionalId);

    profissional.filaPausada = false;

    return this.profissionalRepository.save(profissional);
  }

  // RF008: chama o próximo da fila (maior prioridade; empate, quem chegou antes).
  // O paciente continua AGUARDANDO, mas fica "em chamada" (chamadoEm preenchido)
  // até o atendente iniciar o atendimento ou registrar a ausência.
  async chamarProximo(profissionalId: number) {
    const profissional = await this.buscarProfissional(profissionalId);

    if (profissional.filaPausada) {
      throw new ConflictException('A fila está pausada');
    }

    const aguardando = await this.atendimentoRepository.find({
      where: {
        status: StatusAtendimento.AGUARDANDO,
        chamadoEm: IsNull(),
        dataHoraChegada: LessThanOrEqual(fimDoDiaHoje()),
        profissional: { id: profissionalId },
      },
      relations: { paciente: true, profissional: true },
      order: { dataHoraChegada: 'ASC' },
    });

    const proximo = ordenarFila(aguardando)[0];

    if (!proximo) {
      throw new NotFoundException('Não há pacientes aguardando');
    }

    proximo.chamadoEm = new Date();

    const salvo = await this.atendimentoRepository.save(proximo);
    await this.notificacao?.avisarChamada(
      proximo.paciente?.id,
      profissional.consultorio,
    );

    return salvo;
  }

  // "Iniciar atendimento": só quem foi chamado pode ser atendido
  async iniciarAtendimento(id: number) {
    const atendimento = await this.buscarAtendimento(id);

    if (
      atendimento.status !== StatusAtendimento.AGUARDANDO ||
      !atendimento.chamadoEm
    ) {
      throw new BadRequestException(
        'Chame o paciente antes de iniciar o atendimento',
      );
    }

    atendimento.status = StatusAtendimento.EM_ATENDIMENTO;

    return this.atendimentoRepository.save(atendimento);
  }

  // "Chamar novamente": reinicia o contador da chamada
  async chamarNovamente(id: number) {
    const atendimento = await this.buscarAtendimento(id);

    if (
      atendimento.status !== StatusAtendimento.AGUARDANDO ||
      !atendimento.chamadoEm
    ) {
      throw new BadRequestException('O paciente não está em chamada');
    }

    atendimento.chamadoEm = new Date();

    const salvo = await this.atendimentoRepository.save(atendimento);
    await this.notificacao?.avisarChamada(
      atendimento.paciente?.id,
      atendimento.profissional?.consultorio,
    );

    return salvo;
  }

  // Tempo médio de atendimento do profissional, base da estimativa de espera
  async definirTempoMedio(profissionalId: number, minutos: number) {
    const profissional = await this.buscarProfissional(profissionalId);

    if (!Number.isInteger(minutos) || minutos < 1 || minutos > 240) {
      throw new BadRequestException(
        'O tempo médio deve ser um número inteiro de 1 a 240 minutos',
      );
    }

    profissional.tempoMedioMinutos = minutos;

    return this.profissionalRepository.save(profissional);
  }

  // Cria um novo atendimento para um paciente
  async criarAtendimento(dados: {
    pacienteId: number;
    senha: string;
    profissionalId?: number;
  }) {
    const paciente = await this.pacienteRepository.findOne({
      where: { id: dados.pacienteId },
    });

    if (!paciente) {
      throw new NotFoundException('Paciente não encontrado');
    }

    let profissional: Profissional | null = null;

    if (dados.profissionalId) {
      profissional = await this.profissionalRepository.findOne({
        where: { id: dados.profissionalId },
      });

      if (!profissional) {
        throw new NotFoundException('Profissional não encontrado');
      }
    }

    const atendimento = this.atendimentoRepository.create({
      paciente,
      profissional,
      senha: dados.senha,
      status: StatusAtendimento.AGUARDANDO,
    });

    return this.atendimentoRepository.save(atendimento);
  }
}
