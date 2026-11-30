import { describe, expect, it, vi } from 'vitest';

import { PacientesService } from './pacientes.service.js';

function criarServico() {
  const pacienteRepository = {
    create: vi.fn((dados: unknown) => dados),
    save: vi.fn(async (dados: object) => ({ ...dados })),
    find: vi.fn().mockResolvedValue([]),
  };
  const service = new PacientesService(pacienteRepository as never);

  return { service, pacienteRepository };
}

describe('PacientesService.criar: Cartão SUS e CEP', () => {
  it('guarda só os dígitos do Cartão SUS e do CEP', async () => {
    const { service, pacienteRepository } = criarServico();

    await service.criar({
      nome: 'Ana',
      identificador: '123.456.789-09',
      cartaoSus: '700 0000 0000 0001',
      cep: '63900-000',
    });

    expect(pacienteRepository.create.mock.calls[0][0]).toMatchObject({
      cartaoSus: '700000000000001',
      cep: '63900000',
    });
  });

  it('sem Cartão SUS e CEP grava nulo', async () => {
    const { service, pacienteRepository } = criarServico();

    await service.criar({ nome: 'Ana', identificador: '123.456.789-09' });

    expect(pacienteRepository.create.mock.calls[0][0]).toMatchObject({
      cartaoSus: null,
      cep: null,
    });
  });

  it('recusa Cartão SUS com menos de 15 dígitos e não grava', async () => {
    const { service, pacienteRepository } = criarServico();

    await expect(
      service.criar({
        nome: 'Ana',
        identificador: '1',
        cartaoSus: '70000000000000',
      }),
    ).rejects.toThrow('Cartão SUS deve ter 15 dígitos');
    expect(pacienteRepository.save).not.toHaveBeenCalled();
  });

  it('recusa CEP com menos de 8 dígitos e não grava', async () => {
    const { service, pacienteRepository } = criarServico();

    await expect(
      service.criar({ nome: 'Ana', identificador: '1', cep: '6390000' }),
    ).rejects.toThrow('CEP deve ter 8 dígitos');
    expect(pacienteRepository.save).not.toHaveBeenCalled();
  });

  it('CPF, e-mail ou Cartão SUS repetido vira conflito (409)', async () => {
    const { service, pacienteRepository } = criarServico();
    pacienteRepository.save.mockRejectedValue({ code: '23505' });

    await expect(
      service.criar({ nome: 'Ana', identificador: '123.456.789-09' }),
    ).rejects.toThrow('já cadastrado');
  });

  it('outros erros do banco continuam sendo propagados', async () => {
    const { service, pacienteRepository } = criarServico();
    pacienteRepository.save.mockRejectedValue(new Error('banco fora do ar'));

    await expect(
      service.criar({ nome: 'Ana', identificador: '123.456.789-09' }),
    ).rejects.toThrow('banco fora do ar');
  });
});
