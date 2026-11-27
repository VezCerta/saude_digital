import { Module } from '@nestjs/common';
import { TypeOrmModule } from '@nestjs/typeorm';

import { Paciente } from '../entities/paciente.entity.js';
import { NotificacaoService } from './notificacao.service.js';

@Module({
  imports: [TypeOrmModule.forFeature([Paciente])],
  providers: [NotificacaoService],
  exports: [NotificacaoService],
})
export class NotificacoesModule {}
