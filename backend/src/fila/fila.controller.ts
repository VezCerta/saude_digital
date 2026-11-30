import {
  Controller,
  Get,
  Patch,
  Post,
  Param,
  ParseIntPipe,
  Body,
  Query,
  ParseEnumPipe,
} from '@nestjs/common';

import { ApiBody } from '@nestjs/swagger';

import { FilaService } from './fila.service.js';
import {
  PrioridadeAtendimento,
  StatusAtendimento,
} from '../entities/atendimento.entity.js';

@Controller('fila')
export class FilaController {
  constructor(private readonly filaService: FilaService) {}

  // Esta rota precisa vir antes de ':id'
  @Get('profissionais')
  listarProfissionais() {
    return this.filaService.listarProfissionais();
  }

  @Patch('profissionais/:id/pausar')
  pausarFila(@Param('id', ParseIntPipe) id: number) {
    return this.filaService.pausarFila(id);
  }

  @Patch('profissionais/:id/retomar')
  retomarFila(@Param('id', ParseIntPipe) id: number) {
    return this.filaService.retomarFila(id);
  }

  @ApiBody({
    schema: {
      type: 'object',
      required: ['minutos'],
      properties: { minutos: { type: 'number', example: 15 } },
    },
  })
  @Patch('profissionais/:id/tempo-medio')
  definirTempoMedio(
    @Param('id', ParseIntPipe) id: number,
    @Body('minutos', ParseIntPipe) minutos: number,
  ) {
    return this.filaService.definirTempoMedio(id, minutos);
  }

  @ApiBody({
    schema: {
      type: 'object',
      required: ['profissionalId'],
      properties: { profissionalId: { type: 'number' } },
    },
  })
  @Post('proximo')
  chamarProximo(@Body('profissionalId', ParseIntPipe) profissionalId: number) {
    return this.filaService.chamarProximo(profissionalId);
  }

  @Get()
  listarFila(
    @Query('profissionalId', new ParseIntPipe({ optional: true }))
    profissionalId?: number,
    @Query('busca') busca?: string,
  ) {
    return this.filaService.listarFila(profissionalId, busca);
  }

  @Get(':id')
  buscarAtendimento(@Param('id', ParseIntPipe) id: number) {
    return this.filaService.buscarAtendimento(id);
  }

  @ApiBody({
    schema: {
      type: 'object',
      required: ['pacienteId', 'senha'],
      properties: {
        pacienteId: { type: 'number' },
        senha: { type: 'string', example: 'L001' },
        profissionalId: { type: 'number' },
      },
    },
  })
  @Post()
  criarAtendimento(
    @Body()
    dados: {
      pacienteId: number;
      senha: string;
      profissionalId?: number;
    },
  ) {
    return this.filaService.criarAtendimento(dados);
  }

  @ApiBody({
    schema: {
      type: 'object',
      required: ['status'],
      properties: {
        status: {
          type: 'string',
          enum: Object.values(StatusAtendimento),
        },
      },
    },
  })
  @Patch(':id/status')
  atualizarStatus(
    @Param('id', ParseIntPipe) id: number,
    @Body('status', new ParseEnumPipe(StatusAtendimento))
    status: StatusAtendimento,
  ) {
    return this.filaService.atualizarStatus(id, status);
  }

  @Patch(':id/remover')
  removerDaFila(@Param('id', ParseIntPipe) id: number) {
    return this.filaService.removerDaFila(id);
  }

  @ApiBody({
    schema: {
      type: 'object',
      required: ['prioridade'],
      properties: {
        prioridade: {
          type: 'string',
          enum: Object.values(PrioridadeAtendimento),
        },
      },
    },
  })
  @Patch(':id/prioridade')
  definirPrioridade(
    @Param('id', ParseIntPipe) id: number,
    @Body('prioridade', new ParseEnumPipe(PrioridadeAtendimento))
    prioridade: PrioridadeAtendimento,
  ) {
    return this.filaService.definirPrioridade(id, prioridade);
  }

  @Patch(':id/iniciar')
  iniciarAtendimento(@Param('id', ParseIntPipe) id: number) {
    return this.filaService.iniciarAtendimento(id);
  }

  @Patch(':id/chamar-novamente')
  chamarNovamente(@Param('id', ParseIntPipe) id: number) {
    return this.filaService.chamarNovamente(id);
  }

  @Patch(':id/ausencia')
  registrarAusencia(@Param('id', ParseIntPipe) id: number) {
    return this.filaService.registrarAusencia(id);
  }
}
