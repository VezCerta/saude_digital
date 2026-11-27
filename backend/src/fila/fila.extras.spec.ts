import { describe, expect, it, vi } from 'vitest';

import { semAcento } from '../comum/texto.js';
import { StatusAtendimento } from '../entities/atendimento.entity.js';
import { FilaService } from './fila.service.js';
import { estimarEsperaMinutos } from './ordenacao.js';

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
  const notificacao = { avisarChamada: vi.fn().mockResolvedValue(true) };

  const service = new FilaService(
    atendimentoRepository as never,
    {} as never,
    profissionalRepository as never,
    notificacao as never,
  );

  return {
    service,
    atendimentoRepository,
    profissionalRepository,
    notificacao,
  };
}

const aguardando = (id: number, nome: string, tempoMedio?: number) => ({
  id,
  senha: `L00${id}`,
  status: StatusAtendimento.AGUARDANDO,
  prioridade: 'NORMAL',
  chamadoEm: null as Date | null,
  paciente: { id: 100 + id, nome },
  profissional: {
    nome: 'Dr. Ricardo Mendes',
    consultorio: '2',
    tempoMedioMinutos: tempoMedio,
  },
});

describe('semAcento', () => {
  it('tira acentos e maiúsculas', () => {
    expect(semAcento('JOSÉ Antônio Conceição')).toBe('jose antonio conceicao');
  });

  it('aceita nulo e indefinido', () => {
    expect(semAcento(null)).toBe('');
    expect(semAcento(undefined)).toBe('');
  });
});

describe('estimarEsperaMinutos (RF004)', () => {
  it('multiplica as pessoas à frente pelo tempo médio', () => {
    expect(estimarEsperaMinutos(1, 10)).toBe(0);
    expect(estimarEsperaMinutos(3, 10)).toBe(20);
  });

  it('sem tempo médio válido usa 15 minutos', () => {
    expect(estimarEsperaMinutos(3)).toBe(30);
    expect(estimarEsperaMinutos(3, 0)).toBe(30);
    expect(estimarEsperaMinutos(3, null)).toBe(30);
  });

  it('posição inválida nunca dá tempo negativo', () => {
    expect(estimarEsperaMinutos(0, 10)).toBe(0);
  });
});

describe('FilaService: estimativa e busca sem acento', () => {
  it('cada item da fila traz a estimativa de espera', async () => {
    const { service, atendimentoRepository } = criarServico();
    atendimentoRepository.find.mockResolvedValue([
      aguardando(1, 'Ana', 10),
      aguardando(2, 'Bia', 10),
      aguardando(3, 'Caio', 10),
    ]);

    const fila = await service.listarFila(1);

    expect(fila.map((item) => item.estimativaMinutos)).toEqual([0, 10, 20]);
  });

  it('a busca encontra "Antônio" digitando "antonio"', async () => {
    const { service, atendimentoRepository } = criarServico();
    atendimentoRepository.find.mockResolvedValue([
      aguardando(1, 'Antônio Carlos'),
      aguardando(2, 'Bia'),
    ]);

    const fila = await service.listarFila(undefined, 'ANTONIO');

    expect(fila.map((item) => item.paciente.nome)).toEqual(['Antônio Carlos']);
    expect(fila[0].posicao).toBe(1);
  });
});

describe('FilaService.definirTempoMedio', () => {
  it('grava o tempo médio do profissional', async () => {
    const { service, profissionalRepository } = criarServico();
    profissionalRepository.findOne.mockResolvedValue({
      id: 1,
      tempoMedioMinutos: 15,
    });

    const salvo = await service.definirTempoMedio(1, 20);

    expect(salvo.tempoMedioMinutos).toBe(20);
  });

  it.each([[0], [241], [1.5], [Number.NaN]])(
    'recusa o tempo %s e não grava',
    async (minutos) => {
      const { service, profissionalRepository } = criarServico();
      profissionalRepository.findOne.mockResolvedValue({ id: 1 });

      await expect(service.definirTempoMedio(1, minutos)).rejects.toThrow(
        'tempo médio',
      );
      expect(profissionalRepository.save).not.toHaveBeenCalled();
    },
  );

  it('profissional inexistente lança NotFound', async () => {
    const { service, profissionalRepository } = criarServico();
    profissionalRepository.findOne.mockResolvedValue(null);

    await expect(service.definirTempoMedio(9, 20)).rejects.toThrow(
      'Profissional não encontrado',
    );
  });
});

describe('FilaService: notificação ao chamar (RF005)', () => {
  it('chamar o próximo avisa o paciente com o consultório', async () => {
    const {
      service,
      atendimentoRepository,
      profissionalRepository,
      notificacao,
    } = criarServico();
    profissionalRepository.findOne.mockResolvedValue({
      id: 1,
      filaPausada: false,
      consultorio: '2',
    });
    atendimentoRepository.find.mockResolvedValue([aguardando(1, 'Ana')]);

    await service.chamarProximo(1);

    expect(notificacao.avisarChamada).toHaveBeenCalledWith(101, '2');
  });

  it('chamar novamente avisa o paciente de novo', async () => {
    const { service, atendimentoRepository, notificacao } = criarServico();
    atendimentoRepository.findOne.mockResolvedValue({
      ...aguardando(1, 'Ana'),
      chamadoEm: new Date(),
    });

    await service.chamarNovamente(1);

    expect(notificacao.avisarChamada).toHaveBeenCalledWith(101, '2');
  });

  it('sem ninguém aguardando não envia notificação', async () => {
    const { service, profissionalRepository, notificacao } = criarServico();
    profissionalRepository.findOne.mockResolvedValue({
      id: 1,
      filaPausada: false,
    });

    await expect(service.chamarProximo(1)).rejects.toThrow(
      'Não há pacientes aguardando',
    );
    expect(notificacao.avisarChamada).not.toHaveBeenCalled();
  });

  it('fila pausada não chama nem notifica', async () => {
    const { service, profissionalRepository, notificacao } = criarServico();
    profissionalRepository.findOne.mockResolvedValue({
      id: 1,
      filaPausada: true,
    });

    await expect(service.chamarProximo(1)).rejects.toThrow('fila está pausada');
    expect(notificacao.avisarChamada).not.toHaveBeenCalled();
  });
});
