import { Injectable, Logger } from '@nestjs/common';
import { ConfigService } from '@nestjs/config';
import { InjectRepository } from '@nestjs/typeorm';
import { Repository } from 'typeorm';

import { Paciente } from '../entities/paciente.entity.js';

type Mensageiro = { send(mensagem: object): Promise<string> };

type FirebaseAdmin = {
  apps: unknown[];
  initializeApp(opcoes: { credential: unknown }): unknown;
  credential: { cert(conta: object): unknown };
  messaging(): Mensageiro;
};

// Notificações push (FCM). Só funcionam com a variável FIREBASE_SERVICE_ACCOUNT
// (JSON da conta de serviço, puro ou em base64) e com o pacote firebase-admin
// instalado. Sem isso, tudo vira no-op e nunca atrapalha o fluxo da fila.
@Injectable()
export class NotificacaoService {
  private readonly logger = new Logger(NotificacaoService.name);
  private mensageiro: Mensageiro | null | undefined;

  constructor(
    @InjectRepository(Paciente)
    private readonly pacienteRepository: Repository<Paciente>,
    private readonly config: ConfigService,
  ) {}

  private lerContaDeServico(): object | null {
    const bruto = this.config.get<string>('FIREBASE_SERVICE_ACCOUNT');

    if (!bruto) {
      return null;
    }

    try {
      const texto = bruto.trim().startsWith('{')
        ? bruto
        : Buffer.from(bruto, 'base64').toString('utf8');

      return JSON.parse(texto) as object;
    } catch {
      this.logger.warn(
        'FIREBASE_SERVICE_ACCOUNT inválida: notificações desativadas',
      );
      return null;
    }
  }

  private async obterMensageiro(): Promise<Mensageiro | null> {
    if (this.mensageiro !== undefined) {
      return this.mensageiro;
    }

    this.mensageiro = null;
    const conta = this.lerContaDeServico();

    if (!conta) {
      this.logger.log('Notificações push desativadas (sem credencial)');
      return null;
    }

    try {
      // Import dinâmico: o build não depende do pacote estar instalado
      const nome: string = 'firebase-admin';
      const modulo = (await import(nome)) as Partial<FirebaseAdmin> & {
        default?: FirebaseAdmin;
      };
      const admin = (modulo.default ?? modulo) as FirebaseAdmin;

      if (admin.apps.length === 0) {
        admin.initializeApp({ credential: admin.credential.cert(conta) });
      }

      this.mensageiro = admin.messaging();
    } catch (erro) {
      this.logger.warn(
        `Não foi possível iniciar o Firebase: ${(erro as Error).message}`,
      );
    }

    return this.mensageiro;
  }

  // Avisa o paciente que chegou a vez dele
  async avisarChamada(
    pacienteId: number | undefined,
    consultorio?: string | null,
  ) {
    if (!pacienteId) {
      return false;
    }

    return this.enviar(
      pacienteId,
      'Sua vez chegou',
      consultorio
        ? `Dirija-se ao consultório ${consultorio}.`
        : 'Dirija-se ao atendimento.',
      { tipo: 'CHAMADA' },
    );
  }

  async enviar(
    pacienteId: number,
    titulo: string,
    corpo: string,
    dados: Record<string, string> = {},
  ): Promise<boolean> {
    try {
      const mensageiro = await this.obterMensageiro();

      if (!mensageiro) {
        return false;
      }

      const paciente = await this.pacienteRepository.findOne({
        where: { id: pacienteId },
        select: { id: true, fcmToken: true },
      });

      if (!paciente?.fcmToken) {
        return false;
      }

      await mensageiro.send({
        token: paciente.fcmToken,
        notification: { title: titulo, body: corpo },
        data: dados,
      });

      return true;
    } catch (erro) {
      this.logger.warn(
        `Falha ao enviar notificação: ${(erro as Error).message}`,
      );
      return false;
    }
  }
}
