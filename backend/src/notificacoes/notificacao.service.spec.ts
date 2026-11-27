import { describe, expect, it, vi } from 'vitest';

import { NotificacaoService } from './notificacao.service.js';

function criarServico(credencial?: string) {
  const pacienteRepository = { findOne: vi.fn() };
  const config = { get: vi.fn().mockReturnValue(credencial) };
  const service = new NotificacaoService(
    pacienteRepository as never,
    config as never,
  );

  return { service, pacienteRepository };
}

function comMensageiro(service: NotificacaoService) {
  const mensageiro = { send: vi.fn().mockResolvedValue('id-1') };
  vi.spyOn(
    service as unknown as { obterMensageiro: () => Promise<unknown> },
    'obterMensageiro',
  ).mockResolvedValue(mensageiro);

  return mensageiro;
}

describe('NotificacaoService (FCM)', () => {
  it('sem credencial não envia nada e não consulta o banco', async () => {
    const { service, pacienteRepository } = criarServico(undefined);

    expect(await service.avisarChamada(7, '2')).toBe(false);
    expect(pacienteRepository.findOne).not.toHaveBeenCalled();
  });

  it('credencial inválida desativa as notificações sem lançar erro', async () => {
    const { service } = criarServico('isto-nao-e-json');

    await expect(service.avisarChamada(7, '2')).resolves.toBe(false);
  });

  it('credencial válida sem o Firebase disponível não lança erro', async () => {
    const { service } = criarServico(
      JSON.stringify({ project_id: 'teste', client_email: 'a@b.c' }),
    );

    await expect(service.avisarChamada(7, '2')).resolves.toBe(false);
  });

  it('envia a chamada para o token do paciente com o consultório', async () => {
    const { service, pacienteRepository } = criarServico('{}');
    const mensageiro = comMensageiro(service);
    pacienteRepository.findOne.mockResolvedValue({ id: 7, fcmToken: 'tk-7' });

    expect(await service.avisarChamada(7, '2')).toBe(true);

    expect(mensageiro.send).toHaveBeenCalledWith({
      token: 'tk-7',
      notification: {
        title: 'Sua vez chegou',
        body: 'Dirija-se ao consultório 2.',
      },
      data: { tipo: 'CHAMADA' },
    });
  });

  it('sem consultório usa a mensagem genérica', async () => {
    const { service, pacienteRepository } = criarServico('{}');
    const mensageiro = comMensageiro(service);
    pacienteRepository.findOne.mockResolvedValue({ id: 7, fcmToken: 'tk-7' });

    await service.avisarChamada(7, null);

    expect(mensageiro.send).toHaveBeenCalledWith(
      expect.objectContaining({
        notification: expect.objectContaining({
          body: 'Dirija-se ao atendimento.',
        }),
      }),
    );
  });

  it('paciente sem token cadastrado não recebe nada', async () => {
    const { service, pacienteRepository } = criarServico('{}');
    const mensageiro = comMensageiro(service);
    pacienteRepository.findOne.mockResolvedValue({ id: 7, fcmToken: null });

    expect(await service.avisarChamada(7)).toBe(false);
    expect(mensageiro.send).not.toHaveBeenCalled();
  });

  it('sem id de paciente não faz nada', async () => {
    const { service, pacienteRepository } = criarServico('{}');

    expect(await service.avisarChamada(undefined)).toBe(false);
    expect(pacienteRepository.findOne).not.toHaveBeenCalled();
  });

  it('falha no envio devolve false e nunca derruba a fila', async () => {
    const { service, pacienteRepository } = criarServico('{}');
    const mensageiro = comMensageiro(service);
    mensageiro.send.mockRejectedValue(new Error('token expirado'));
    pacienteRepository.findOne.mockResolvedValue({ id: 7, fcmToken: 'tk-7' });

    await expect(service.avisarChamada(7, '2')).resolves.toBe(false);
  });
});
