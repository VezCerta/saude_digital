import { afterEach, describe, expect, it, vi } from 'vitest';

import { ConsultasService } from './consultas.service.js';
import {
  PrioridadeAtendimento,
  StatusAtendimento,
} from '../entities/atendimento.entity.js';

function criarServico() {
  const atendimentoRepository = {
    find: vi.fn().mockResolvedValue([]),
    findOne: vi.fn().mockResolvedValue(null),
    create: vi.fn((dados: unknown) => dados),
    save: vi.fn(async (dados: unknown) => dados),
  };
  const pacienteRepository = { findOne: vi.fn().mockResolvedValue({ id: 1 }) };
  const profissionalRepository = {
    findOne: vi.fn().mockResolvedValue({ id: 2 }),
  };

  const service = new ConsultasService(
    atendimentoRepository as never,
    pacienteRepository as never,
    profissionalRepository as never,
  );

  return { service, atendimentoRepository };
}

describe('Cadastro de consulta: prioridade, data e horário', () => {
  afterEach(() => {
    vi.useRealTimers();
  });

  it('sem prioridade informada cadastra como NORMAL', async () => {
    const { service } = criarServico();

    const resultado = await service.criar({ pacienteId: 1, profissionalId: 2 });

    expect(resultado.prioridade).toBe(PrioridadeAtendimento.NORMAL);
  });

  it('grava a prioridade escolhida', async () => {
    const { service } = criarServico();

    const resultado = await service.criar({
      pacienteId: 1,
      profissionalId: 2,
      prioridade: 'URGENTE',
    });

    expect(resultado.prioridade).toBe(PrioridadeAtendimento.URGENTE);
  });

  it('recusa prioridade inválida', async () => {
    const { service, atendimentoRepository } = criarServico();

    await expect(
      service.criar({ pacienteId: 1, profissionalId: 2, prioridade: 'XPTO' }),
    ).rejects.toThrow('Prioridade inválida');
    expect(atendimentoRepository.save).not.toHaveBeenCalled();
  });

  it('agenda na data e no horário informados, no fuso -03:00', async () => {
    const { service } = criarServico();

    const resultado = await service.criar({
      pacienteId: 1,
      profissionalId: 2,
      data: '2026-11-20',
      horario: '08:00',
    });

    expect(resultado.status).toBe(StatusAtendimento.AGUARDANDO);
    expect(resultado.dataHoraChegada.toISOString()).toBe(
      '2026-11-20T11:00:00.000Z',
    );
  });

  it('recusa data sem horário', async () => {
    const { service } = criarServico();

    await expect(
      service.criar({ pacienteId: 1, profissionalId: 2, data: '2026-11-20' }),
    ).rejects.toThrow('Informe a data e o horário juntos');
  });

  it('recusa horário em formato inválido', async () => {
    const { service } = criarServico();

    await expect(
      service.criar({
        pacienteId: 1,
        profissionalId: 2,
        data: '2026-11-20',
        horario: '25:99',
      }),
    ).rejects.toThrow('Data ou horário inválido');
  });

  it('recusa horário já ocupado pelo mesmo profissional', async () => {
    const { service, atendimentoRepository } = criarServico();
    atendimentoRepository.findOne.mockResolvedValue({ id: 9 });

    await expect(
      service.criar({
        pacienteId: 1,
        profissionalId: 2,
        data: '2026-11-20',
        horario: '08:00',
      }),
    ).rejects.toThrow('Horário indisponível');
    expect(atendimentoRepository.save).not.toHaveBeenCalled();
  });
});

describe('Horários livres', () => {
  afterEach(() => {
    vi.useRealTimers();
  });

  it('lista os 16 horários quando o dia está livre', async () => {
    vi.useFakeTimers();
    vi.setSystemTime(new Date('2026-11-10T15:00:00Z'));
    const { service } = criarServico();

    const resultado = await service.listarHorarios(2, '2026-11-20');

    expect(resultado.horarios).toHaveLength(16);
    expect(resultado.horarios[0]).toBe('08:00');
    expect(resultado.horarios).not.toContain('12:00');
  });

  it('tira os horários que já têm consulta marcada', async () => {
    vi.useFakeTimers();
    vi.setSystemTime(new Date('2026-11-10T15:00:00Z'));
    const { service, atendimentoRepository } = criarServico();
    atendimentoRepository.find.mockResolvedValue([
      { dataHoraChegada: new Date('2026-11-20T11:00:00Z') },
    ]);

    const resultado = await service.listarHorarios(2, '2026-11-20');

    expect(resultado.horarios).not.toContain('08:00');
    expect(resultado.horarios).toContain('08:30');
    expect(resultado.horarios).toHaveLength(15);
  });

  it('no dia de hoje não oferece horários que já passaram', async () => {
    vi.useFakeTimers();
    vi.setSystemTime(new Date('2026-11-20T15:00:00Z'));
    const { service } = criarServico();

    const resultado = await service.listarHorarios(2, '2026-11-20');

    expect(resultado.horarios[0]).toBe('14:00');
  });

  it('recusa data em formato inválido', async () => {
    const { service } = criarServico();

    await expect(service.listarHorarios(2, '20/11/2026')).rejects.toThrow(
      'Data inválida',
    );
  });
});
