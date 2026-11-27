import {
  Body,
  Controller,
  Get,
  HttpCode,
  Param,
  ParseIntPipe,
  Patch,
  Post,
  Req,
  UseGuards,
} from '@nestjs/common';
import { ApiBearerAuth, ApiBody } from '@nestjs/swagger';

import { JwtAuthGuard } from '../auth/jwt-auth.guard.js';
import { PacienteAppService } from './paciente-app.service.js';
import { PacienteAuthGuard } from './paciente-auth.guard.js';

// Rotas do app do paciente
@Controller('paciente')
export class PacienteAppController {
  constructor(private readonly service: PacienteAppService) {}

  @ApiBody({
    schema: {
      type: 'object',
      required: ['senha'],
      properties: {
        login: { type: 'string', description: 'CPF ou e-mail' },
        email: { type: 'string' },
        cpf: { type: 'string' },
        senha: { type: 'string' },
      },
    },
  })
  @Post('login')
  @HttpCode(200)
  login(
    @Body()
    dados: {
      login?: string;
      email?: string;
      cpf?: string;
      senha: string;
    },
  ) {
    return this.service.login(
      dados?.login ?? dados?.email ?? dados?.cpf ?? '',
      dados?.senha,
    );
  }

  // Rota pública: o paciente se cadastra pelo app e já recebe o token
  @ApiBody({
    schema: {
      type: 'object',
      required: ['nome', 'cpf', 'senha'],
      properties: {
        nome: { type: 'string' },
        cpf: {
          type: 'string',
          description: '11 dígitos, com ou sem pontuação',
        },
        senha: { type: 'string', description: 'mínimo 6 caracteres' },
        email: { type: 'string' },
        telefone: { type: 'string' },
        dataNascimento: { type: 'string', example: '1985-05-15' },
        endereco: { type: 'string' },
        cartaoSus: { type: 'string', description: '15 dígitos' },
        cep: { type: 'string', description: '8 dígitos' },
      },
    },
  })
  @Post('cadastro')
  cadastrar(
    @Body()
    dados: {
      nome?: string;
      cpf?: string;
      identificador?: string;
      senha?: string;
      email?: string;
      telefone?: string;
      dataNascimento?: string;
      endereco?: string;
      cartaoSus?: string;
      cep?: string;
    },
  ) {
    return this.service.cadastrar(dados ?? {});
  }

  @ApiBearerAuth()
  @UseGuards(PacienteAuthGuard)
  @Get('me')
  perfil(@Req() req: { pacienteId: number }) {
    return this.service.perfil(req.pacienteId);
  }

  @ApiBearerAuth()
  @ApiBody({
    schema: {
      type: 'object',
      required: ['token'],
      properties: {
        token: { type: 'string', description: 'token FCM do aparelho' },
      },
    },
  })
  @UseGuards(PacienteAuthGuard)
  @Patch('fcm-token')
  registrarFcmToken(
    @Req() req: { pacienteId: number },
    @Body('token') token: string,
  ) {
    return this.service.registrarFcmToken(req.pacienteId, token);
  }
}

// Rota do FUNCIONÁRIO: protegida, senão qualquer um trocaria a senha de um paciente
@Controller('pacientes')
export class PacientesSenhaController {
  constructor(private readonly service: PacienteAppService) {}

  @ApiBearerAuth()
  @UseGuards(JwtAuthGuard)
  @Patch(':id/senha')
  redefinirSenha(
    @Param('id', ParseIntPipe) id: number,
    @Body('novaSenha') novaSenha: string,
  ) {
    return this.service.redefinirSenha(id, novaSenha);
  }
}
