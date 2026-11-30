import { compare } from 'bcryptjs';
import { describe, expect, it, vi } from 'vitest';

import { PacienteAppService } from './paciente-app.service.js';
import { PacienteFilaService } from './paciente-fila.service.js';

function criarServico() {
  const pacienteRepository = {
    create: vi.fn((dados: unknown) => dados),
    save: vi.fn(async (dados: object) => ({ id: 21, ...dados })),
    findOne: vi.fn(),
  };
  const jwtService = { signAsync: vi.fn().mockResolvedValue('token-novo') };
  const service = new PacienteAppService(
    pacienteRepository as never,
    jwtService as never,
  );

  return { service, pacienteRepository, jwtService };
}

const dadosValidos = {
  nome: ' Ana Lima ',
  cpf: '123.456.789-09',
  senha: 'segredo1',
  email: ' ANA@EMAIL.COM ',
  telefone: '(88) 99999-0000',
  dataNascimento: '1990-02-10',
  endereco: ' Rua A, 10 ',
  cartaoSus: '700 0000 0000 0001',
  cep: '63900-000',
};

describe('PacienteAppService.cadastrar (cadastro pelo app)', () => {
  it('cadastra normalizando os dados, guarda só o hash e devolve o token', async () => {
    const { service, pacienteRepository, jwtService } = criarServico();

    const resultado = await service.cadastrar(dadosValidos);

    const gravado = pacienteRepository.create.mock.calls[0][0] as {
      senhaHash: string;
    };
    expect(gravado).toMatchObject({
      nome: 'Ana Lima',
      identificador: '123.456.789-09',
      email: 'ana@email.com',
      telefone: '(88) 99999-0000',
      dataNascimento: '1990-02-10',
      endereco: 'Rua A, 10',
      cartaoSus: '700000000000001',
      cep: '63900000',
    });
    expect(gravado.senhaHash).not.toBe('segredo1');
    expect(await compare('segredo1', gravado.senhaHash)).toBe(true);
    expect(jwtService.signAsync).toHaveBeenCalledWith({
      sub: 21,
      tipo: 'paciente',
    });
    expect(resultado.accessToken).toBe('token-novo');
    expect(resultado.paciente).toMatchObject({
      id: 21,
      nome: 'Ana Lima',
      cpf: '***.456.789-**',
    });
    expect(JSON.stringify(resultado)).not.toContain('senhaHash');
  });

  it('aceita o CPF só com dígitos e formata na gravação', async () => {
    const { service, pacienteRepository } = criarServico();

    await service.cadastrar({ ...dadosValidos, cpf: '12345678909' });

    expect(pacienteRepository.create.mock.calls[0][0]).toMatchObject({
      identificador: '123.456.789-09',
    });
  });

  it('aceita "identificador" no lugar de "cpf"', async () => {
    const { service, pacienteRepository } = criarServico();
    const { cpf, ...semCpf } = dadosValidos;

    await service.cadastrar({ ...semCpf, identificador: cpf });

    expect(pacienteRepository.create.mock.calls[0][0]).toMatchObject({
      identificador: '123.456.789-09',
    });
  });

  it('só o nome, o CPF e a senha são obrigatórios', async () => {
    const { service, pacienteRepository } = criarServico();

    await service.cadastrar({
      nome: 'Ana',
      cpf: '12345678909',
      senha: 'segredo1',
    });

    expect(pacienteRepository.create.mock.calls[0][0]).toMatchObject({
      email: null,
      telefone: null,
      dataNascimento: null,
      endereco: null,
      cartaoSus: null,
      cep: null,
    });
  });

  it.each([
    [{ nome: '   ' }, 'Informe o nome'],
    [{ cpf: '123' }, 'O CPF deve ter 11 dígitos'],
    [{ senha: '123' }, 'pelo menos 6 caracteres'],
    [{ email: 'sem-arroba' }, 'E-mail inválido'],
    [{ dataNascimento: '2999-01-01' }, 'Data de nascimento inválida'],
    [{ dataNascimento: '10/02/1990' }, 'Data de nascimento inválida'],
    [{ cartaoSus: '123' }, 'Cartão SUS deve ter 15 dígitos'],
    [{ cep: '123' }, 'CEP deve ter 8 dígitos'],
  ])('recusa dados inválidos %j e não grava', async (alteracao, mensagem) => {
    const { service, pacienteRepository } = criarServico();

    await expect(
      service.cadastrar({ ...dadosValidos, ...alteracao }),
    ).rejects.toThrow(mensagem);
    expect(pacienteRepository.save).not.toHaveBeenCalled();
  });

  it('CPF, e-mail ou Cartão SUS repetido vira conflito (409)', async () => {
    const { service, pacienteRepository } = criarServico();
    pacienteRepository.save.mockRejectedValue({ code: '23505' });

    await expect(service.cadastrar(dadosValidos)).rejects.toThrow(
      'já cadastrado',
    );
  });

  it('outros erros do banco continuam sendo propagados', async () => {
    const { service, pacienteRepository } = criarServico();
    pacienteRepository.save.mockRejectedValue(new Error('banco fora do ar'));

    await expect(service.cadastrar(dadosValidos)).rejects.toThrow(
      'banco fora do ar',
    );
  });
});

describe('PacienteAppService.registrarFcmToken', () => {
  it('guarda o token do aparelho no paciente', async () => {
    const { service, pacienteRepository } = criarServico();
    pacienteRepository.findOne.mockResolvedValue({ id: 10, fcmToken: null });

    const resultado = await service.registrarFcmToken(10, ' token-abc ');

    expect(pacienteRepository.save).toHaveBeenCalledWith({
      id: 10,
      fcmToken: 'token-abc',
    });
    expect(resultado).toEqual({ mensagem: 'Token de notificação registrado' });
  });

  it.each([[''], ['   '], ['x'.repeat(256)], [undefined as never]])(
    'recusa token inválido %#',
    async (token) => {
      const { service, pacienteRepository } = criarServico();

      await expect(service.registrarFcmToken(10, token)).rejects.toThrow(
        'Token de notificação inválido',
      );
      expect(pacienteRepository.save).not.toHaveBeenCalled();
    },
  );

  it('paciente inexistente lança NotFound', async () => {
    const { service, pacienteRepository } = criarServico();
    pacienteRepository.findOne.mockResolvedValue(null);

    await expect(service.registrarFcmToken(99, 'abc')).rejects.toThrow(
      'Paciente não encontrado',
    );
  });
});

describe('PacienteFilaService.estimativa (RF004)', () => {
  function criarFila() {
    const atendimentoRepository = { find: vi.fn(), findOne: vi.fn() };
    const profissionalRepository = { findOne: vi.fn() };
    const service = new PacienteFilaService(
      atendimentoRepository as never,
      profissionalRepository as never,
      {} as never,
    );

    return { service, atendimentoRepository, profissionalRepository };
  }

  const dra = {
    id: 2,
    nome: 'Dra. Luiza Freitas',
    cargo: 'Dentista',
    tempoMedioMinutos: 20,
  };
  const pessoa = (id: number, nome: string) => ({ paciente: { id, nome } });

  it('calcula quem está à frente e o tempo aproximado', async () => {
    const { service, atendimentoRepository, profissionalRepository } =
      criarFila();
    profissionalRepository.findOne.mockResolvedValue(dra);
    atendimentoRepository.find.mockResolvedValue([
      pessoa(1, 'Antônio'),
      pessoa(2, 'Bia'),
      pessoa(10, 'João'),
    ]);

    const resultado = await service.estimativa(10, 2);

    expect(resultado).toMatchObject({
      minhaPosicao: 3,
      aFrente: 2,
      estimativaMinutos: 40,
    });
  });

  it('o primeiro da fila não espera', async () => {
    const { service, atendimentoRepository, profissionalRepository } =
      criarFila();
    profissionalRepository.findOne.mockResolvedValue(dra);
    atendimentoRepository.find.mockResolvedValue([pessoa(10, 'João')]);

    const resultado = await service.estimativa(10, 2);

    expect(resultado).toMatchObject({ aFrente: 0, estimativaMinutos: 0 });
  });

  it('sem tempo médio cadastrado usa 15 minutos por pessoa', async () => {
    const { service, atendimentoRepository, profissionalRepository } =
      criarFila();
    profissionalRepository.findOne.mockResolvedValue({
      ...dra,
      tempoMedioMinutos: undefined,
    });
    atendimentoRepository.find.mockResolvedValue([
      pessoa(1, 'Antônio'),
      pessoa(10, 'João'),
    ]);

    const resultado = await service.estimativa(10, 2);

    expect(resultado.estimativaMinutos).toBe(15);
  });

  it('paciente fora da fila escolhida recebe estimativa nula', async () => {
    const { service, atendimentoRepository, profissionalRepository } =
      criarFila();
    profissionalRepository.findOne.mockResolvedValue(dra);
    atendimentoRepository.find.mockResolvedValue([pessoa(1, 'Antônio')]);

    const resultado = await service.estimativa(10, 2);

    expect(resultado).toMatchObject({
      minhaPosicao: null,
      aFrente: null,
      estimativaMinutos: null,
    });
  });

  it('paciente fora de qualquer fila recebe tudo nulo', async () => {
    const { service, atendimentoRepository } = criarFila();
    atendimentoRepository.findOne.mockResolvedValue(null);

    const resultado = await service.estimativa(10);

    expect(resultado).toEqual({
      profissional: null,
      minhaPosicao: null,
      aFrente: null,
      estimativaMinutos: null,
    });
  });
});
