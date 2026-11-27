import {
  Body,
  Controller,
  Get,
  ParseIntPipe,
  Post,
  Query,
} from '@nestjs/common';

import { ApiBody } from '@nestjs/swagger';

import { ConsultasService } from './consultas.service.js';

@Controller('consultas')
export class ConsultasController {
  constructor(private readonly service: ConsultasService) {}

  @Get()
  listar(
    @Query('profissionalId', new ParseIntPipe({ optional: true }))
    profissionalId?: number,
    @Query('data') data?: string,
  ) {
    return this.service.listar(profissionalId, data);
  }

  @Get('horarios')
  listarHorarios(
    @Query('profissionalId', ParseIntPipe) profissionalId: number,
    @Query('data') data?: string,
  ) {
    return this.service.listarHorarios(profissionalId, data);
  }

  @ApiBody({
    schema: {
      type: 'object',
      required: ['pacienteId', 'profissionalId'],
      properties: {
        pacienteId: { type: 'number' },
        profissionalId: { type: 'number' },
        prioridade: {
          type: 'string',
          enum: ['NORMAL', 'PREFERENCIAL', 'URGENTE'],
        },
        data: { type: 'string', example: '2026-12-01' },
        horario: { type: 'string', example: '08:30' },
      },
    },
  })
  @Post()
  criar(
    @Body()
    dados: {
      pacienteId: number;
      profissionalId: number;
      prioridade?: string;
      data?: string;
      horario?: string;
    },
  ) {
    return this.service.criar(dados);
  }
}
