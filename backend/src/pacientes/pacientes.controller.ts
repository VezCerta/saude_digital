import { Controller, Post, Get, Body, Query } from '@nestjs/common';
import { ApiBody } from '@nestjs/swagger';

import { PacientesService } from './pacientes.service.js';

@Controller('pacientes')
export class PacientesController {
  constructor(private readonly pacientesService: PacientesService) {}

  @ApiBody({
    schema: {
      type: 'object',
      required: ['nome', 'identificador'],
      properties: {
        nome: { type: 'string' },
        identificador: { type: 'string', description: 'CPF' },
        telefone: { type: 'string' },
        email: { type: 'string' },
        dataNascimento: { type: 'string', example: '1985-05-15' },
        endereco: { type: 'string' },
        senha: { type: 'string', description: 'mínimo 6 caracteres' },
        cartaoSus: { type: 'string', description: '15 dígitos' },
        cep: { type: 'string', description: '8 dígitos' },
      },
    },
  })
  @Post()
  criar(
    @Body()
    dados: {
      nome: string;
      identificador: string;
      telefone?: string;
      email?: string;
      dataNascimento?: string;
      endereco?: string;
      senha?: string;
      cartaoSus?: string;
      cep?: string;
    },
  ) {
    return this.pacientesService.criar(dados);
  }

  @Get()
  listar(@Query('busca') busca?: string) {
    return this.pacientesService.listar(busca);
  }
}
