import { describe, expect, it, vi } from 'vitest';

import { FilaService } from './fila.service.js';
import { ordenarFila } from './ordenacao.js';
import {
  PrioridadeAtendimento,
  StatusAtendimento,
} from '../entities/atendimento.entity.js';

function criarServico() {
  const atendimentoRepository = {
    find: vi.fn().mockResolvedValue([]),
    findOne: vi.fn(),
    save: vi.fn(async (dados: unknown) => dados),
  };
  const profissionalRepository = {
    findOne: vi.fn(),
    save: vi.fn(async (dados: unknown) => dados),
  };

  const service = new FilaService(
    atendimentoRepository as never,
    {} as never,
    profissionalRepository as never,
  );

  return { service, atendimentoRepository, profissionalRepository };
}

const item = (
  id: number,
  nome: string,
  prioridade = PrioridadeAtendimento.NORMAL,
  status = StatusAtendimento.AGUARDANDO,
) => ({
  id,
  senha: `L00${id}`,
  status,
  prioridade,
  ausente: false,
  chamadoEm: null as Date | null,
  paciente: { nome },
  profissional: { nome: 'Dr. Ricardo Mendes' },
});

describe('Ordenação da fila por prioridade (RF003)', () => {
  it('urgente passa na frente, depois prioritário, depois normal', () => {
    const ordem = ordenarFila([
      item(1, 'Normal antigo'),
      item(2, 'Prioritário', PrioridadeAtendimento.PREFERENCIAL),
      item(3, 'Urgente', PrioridadeAtendimento.URGENTE),
    ]);

    expect(ordem.map((i) => i.paciente.nome)).toEqual([
      'Urgente',
      'Prioritário',
      'Normal antigo',
    ]);
  });

  it('em empate de prioridade mantém a ordem de chegada', () => {
    const ordem = ordenarFila([
      item(1, 'Primeiro'),
      item(2, 'Segundo'),
      item(3, 'Terceiro'),
    ]);

    expect(ordem.map((i) => i.id)).toEqual([1, 2, 3]);
  });

  it('quem já está em atendimento não é ultrapassado por um urgente', () => {
    const ordem = ordenarFila([
      item(
        1,
        'Em atendimento',
        PrioridadeAtendimento.NORMAL,
        StatusAtendimento.EM_ATENDIMENTO,
      ),
      item(2, 'Urgente', PrioridadeAtendimento.URGENTE),
    ]);

    expect(ordem[0].paciente.nome).toBe('Em atendimento');
  });

  it('item sem prioridade é tratado como normal', () => {
    const semPrioridade = { id: 1, status: StatusAtendimento.AGUARDANDO };
    const urgente = item(2, 'Urgente', PrioridadeAtendimento.URGENTE);

    expect(ordenarFila([semPrioridade, urgente])[0].id).toBe(2);
  });

  it('a fila listada recalcula as posições pela prioridade', async () => {
    const { service, atendimentoRepository } = criarServico();
    atendimentoRepository.find.mockResolvedValue([
      item(1, 'Normal'),
      item(2, 'Urgente', PrioridadeAtendimento.URGENTE),
    ]);

    const fila = await service.listarFila(1);

    expect(fila.map((i) => [i.posicao, i.paciente.nome])).toEqual([
      [1, 'Urgente'],
      [2, 'Normal'],
    ]);
  });
});

describe('Alterar prioridade', () => {
  it('grava a nova prioridade de quem está na fila', async () => {
    const { service, atendimentoRepository } = criarServico();
    atendimentoRepository.findOne.mockResolvedValue(item(1, 'Maria'));

    const resultado = await service.definirPrioridade(
      1,
      PrioridadeAtendimento.URGENTE,
    );

    expect(resultado.prioridade).toBe(PrioridadeAtendimento.URGENTE);
    expect(atendimentoRepository.save).toHaveBeenCalledTimes(1);
  });

  it('recusa alterar a prioridade de quem já saiu da fila', async () => {
    const { service, atendimentoRepository } = criarServico();
    atendimentoRepository.findOne.mockResolvedValue(
      item(
        1,
        'Maria',
        PrioridadeAtendimento.NORMAL,
        StatusAtendimento.FINALIZADO,
      ),
    );

    await expect(
      service.definirPrioridade(1, PrioridadeAtendimento.URGENTE),
    ).rejects.toThrow('Só é possível alterar a prioridade');
    expect(atendimentoRepository.save).not.toHaveBeenCalled();
  });

  it('atendimento inexistente devolve erro de não encontrado', async () => {
    const { service, atendimentoRepository } = criarServico();
    atendimentoRepository.findOne.mockResolvedValue(null);

    await expect(
      service.definirPrioridade(99, PrioridadeAtendimento.URGENTE),
    ).rejects.toThrow('Atendimento não encontrado');
  });
});

describe('Registrar ausência', () => {
  it('marca como ausente e tira da fila', async () => {
    const { service, atendimentoRepository } = criarServico();
    atendimentoRepository.findOne.mockResolvedValue(item(1, 'Maria'));

    const resultado = await service.registrarAusencia(1);

    expect(resultado.ausente).toBe(true);
    expect(resultado.status).toBe(StatusAtendimento.CANCELADO);
  });

  it('recusa ausência de quem não está na fila', async () => {
    const { service, atendimentoRepository } = criarServico();
    atendimentoRepository.findOne.mockResolvedValue(
      item(
        1,
        'Maria',
        PrioridadeAtendimento.NORMAL,
        StatusAtendimento.CANCELADO,
      ),
    );

    await expect(service.registrarAusencia(1)).rejects.toThrow(
      'Só é possível registrar ausência',
    );
    expect(atendimentoRepository.save).not.toHaveBeenCalled();
  });
});

describe('Pausar e retomar a fila (RF008)', () => {
  it('pausa a fila do profissional', async () => {
    const { service, profissionalRepository } = criarServico();
    profissionalRepository.findOne.mockResolvedValue({
      id: 1,
      filaPausada: false,
    });

    const resultado = await service.pausarFila(1);

    expect(resultado.filaPausada).toBe(true);
  });

  it('retoma a fila do profissional', async () => {
    const { service, profissionalRepository } = criarServico();
    profissionalRepository.findOne.mockResolvedValue({
      id: 1,
      filaPausada: true,
    });

    const resultado = await service.retomarFila(1);

    expect(resultado.filaPausada).toBe(false);
  });

  it('profissional inexistente devolve erro de não encontrado', async () => {
    const { service, profissionalRepository } = criarServico();
    profissionalRepository.findOne.mockResolvedValue(null);

    await expect(service.pausarFila(99)).rejects.toThrow(
      'Profissional não encontrado',
    );
  });
});

describe('Chamar próximo (RF008)', () => {
  it('chama o de maior prioridade e marca a hora da chamada', async () => {
    const { service, atendimentoRepository, profissionalRepository } =
      criarServico();
    profissionalRepository.findOne.mockResolvedValue({
      id: 1,
      filaPausada: false,
    });
    atendimentoRepository.find.mockResolvedValue([
      item(1, 'Normal antigo'),
      item(2, 'Urgente', PrioridadeAtendimento.URGENTE),
    ]);

    const chamado = await service.chamarProximo(1);

    expect(chamado.id).toBe(2);
    expect(chamado.chamadoEm).toBeInstanceOf(Date);
    expect(chamado.status).toBe(StatusAtendimento.AGUARDANDO);
  });

  it('sem prioridades, chama quem chegou primeiro', async () => {
    const { service, atendimentoRepository, profissionalRepository } =
      criarServico();
    profissionalRepository.findOne.mockResolvedValue({
      id: 1,
      filaPausada: false,
    });
    atendimentoRepository.find.mockResolvedValue([
      item(1, 'Primeiro'),
      item(2, 'Segundo'),
    ]);

    const chamado = await service.chamarProximo(1);

    expect(chamado.id).toBe(1);
  });

  it('não chama enquanto a fila está pausada', async () => {
    const { service, atendimentoRepository, profissionalRepository } =
      criarServico();
    profissionalRepository.findOne.mockResolvedValue({
      id: 1,
      filaPausada: true,
    });

    await expect(service.chamarProximo(1)).rejects.toThrow(
      'A fila está pausada',
    );
    expect(atendimentoRepository.find).not.toHaveBeenCalled();
  });

  it('sem ninguém aguardando devolve erro de não encontrado', async () => {
    const { service, profissionalRepository } = criarServico();
    profissionalRepository.findOne.mockResolvedValue({
      id: 1,
      filaPausada: false,
    });

    await expect(service.chamarProximo(1)).rejects.toThrow(
      'Não há pacientes aguardando',
    );
  });

  it('só procura entre os que aguardam, do profissional informado', async () => {
    const { service, atendimentoRepository, profissionalRepository } =
      criarServico();
    profissionalRepository.findOne.mockResolvedValue({
      id: 3,
      filaPausada: false,
    });
    atendimentoRepository.find.mockResolvedValue([item(1, 'Maria')]);

    await service.chamarProximo(3);

    const consulta = atendimentoRepository.find.mock.calls[0][0] as {
      where: { status: StatusAtendimento; profissional: { id: number } };
    };
    expect(consulta.where.status).toBe(StatusAtendimento.AGUARDANDO);
    expect(consulta.where.profissional).toEqual({ id: 3 });
  });
});

describe('Consultas agendadas para dias futuros', () => {
  it('a fila só traz atendimentos até o fim do dia de hoje', async () => {
    const { service, atendimentoRepository } = criarServico();

    await service.listarFila(1);

    const { where } = atendimentoRepository.find.mock.calls[0][0] as {
      where: { dataHoraChegada: { value: Date } };
    };
    expect(where.dataHoraChegada.value).toBeInstanceOf(Date);
  });
});

describe('Fluxo de atendimento: chamar, iniciar, chamar novamente', () => {
  const chamado = () => ({
    ...item(1, 'Maria'),
    chamadoEm: new Date('2026-11-16T11:00:00Z'),
  });

  it('quem foi chamado fica no topo, mesmo com um urgente esperando', () => {
    const ordem = ordenarFila([
      item(2, 'Urgente', PrioridadeAtendimento.URGENTE),
      chamado(),
    ]);

    expect(ordem[0].id).toBe(1);
  });

  it('inicia o atendimento de quem foi chamado', async () => {
    const { service, atendimentoRepository } = criarServico();
    atendimentoRepository.findOne.mockResolvedValue(chamado());

    const resultado = await service.iniciarAtendimento(1);

    expect(resultado.status).toBe(StatusAtendimento.EM_ATENDIMENTO);
  });

  it('não inicia o atendimento de quem ainda não foi chamado', async () => {
    const { service, atendimentoRepository } = criarServico();
    atendimentoRepository.findOne.mockResolvedValue(item(1, 'Maria'));

    await expect(service.iniciarAtendimento(1)).rejects.toThrow(
      'Chame o paciente antes de iniciar',
    );
    expect(atendimentoRepository.save).not.toHaveBeenCalled();
  });

  it('chama novamente e reinicia o contador', async () => {
    const { service, atendimentoRepository } = criarServico();
    const antes = new Date('2026-11-16T11:00:00Z');
    atendimentoRepository.findOne.mockResolvedValue({
      ...item(1, 'Maria'),
      chamadoEm: antes,
    });

    const resultado = await service.chamarNovamente(1);

    expect(resultado.chamadoEm?.getTime()).toBeGreaterThan(antes.getTime());
  });

  it('não chama novamente quem não está em chamada', async () => {
    const { service, atendimentoRepository } = criarServico();
    atendimentoRepository.findOne.mockResolvedValue(item(1, 'Maria'));

    await expect(service.chamarNovamente(1)).rejects.toThrow(
      'O paciente não está em chamada',
    );
  });
});
