import {
  BadRequestException,
  ConflictException,
  Injectable,
  NotFoundException,
  UnauthorizedException,
} from '@nestjs/common';
import { InjectRepository } from '@nestjs/typeorm';
import { JwtService } from '@nestjs/jwt';
import { Repository } from 'typeorm';
import { compare, hash } from 'bcryptjs';

import { apenasDigitos } from '../comum/texto.js';
import { Paciente } from '../entities/paciente.entity.js';

@Injectable()
export class PacienteAppService {
  constructor(
    @InjectRepository(Paciente)
    private readonly pacienteRepository: Repository<Paciente>,

    private readonly jwtService: JwtService,
  ) {}

  // Login com CPF (com ou sem pontuação) ou e-mail
  async login(login: string, senha: string) {
    const texto = String(login ?? '').trim();
    const cpf = texto.replace(/\D/g, '');

    if (!texto || (!texto.includes('@') && !cpf)) {
      throw new UnauthorizedException('CPF/e-mail ou senha inválidos');
    }

    const consulta = this.pacienteRepository
      .createQueryBuilder('paciente')
      .addSelect('paciente.senhaHash');

    if (texto.includes('@')) {
      consulta.where('paciente.email = :email', { email: texto.toLowerCase() });
    } else {
      consulta.where(
        "regexp_replace(paciente.identificador, '\\D', '', 'g') = :cpf",
        { cpf },
      );
    }

    const paciente = await consulta.getOne();

    const senhaCorreta = paciente?.senhaHash
      ? await compare(String(senha ?? ''), paciente.senhaHash)
      : false;

    if (!paciente || !senhaCorreta) {
      throw new UnauthorizedException('CPF/e-mail ou senha inválidos');
    }

    const accessToken = await this.jwtService.signAsync({
      sub: paciente.id,
      tipo: 'paciente',
    });

    return { accessToken, paciente: this.montarPerfil(paciente) };
  }

  // Cadastro feito pelo próprio paciente no app; já devolve o token de acesso
  async cadastrar(dados: {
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
  }) {
    const nome = String(dados.nome ?? '').trim();
    const cpf = apenasDigitos(dados.cpf ?? dados.identificador);
    const email = dados.email?.trim().toLowerCase() || null;
    const cartaoSus = apenasDigitos(dados.cartaoSus);
    const cep = apenasDigitos(dados.cep);
    const nascimento = dados.dataNascimento?.trim() || null;

    if (!nome) {
      throw new BadRequestException('Informe o nome');
    }

    if (cpf.length !== 11) {
      throw new BadRequestException('O CPF deve ter 11 dígitos');
    }

    if (typeof dados.senha !== 'string' || dados.senha.length < 6) {
      throw new BadRequestException('A senha deve ter pelo menos 6 caracteres');
    }

    if (email && !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
      throw new BadRequestException('E-mail inválido');
    }

    if (
      nascimento &&
      (!/^\d{4}-\d{2}-\d{2}$/.test(nascimento) ||
        Number.isNaN(Date.parse(nascimento)) ||
        Date.parse(nascimento) > Date.now())
    ) {
      throw new BadRequestException(
        'Data de nascimento inválida (use AAAA-MM-DD)',
      );
    }

    if (dados.cartaoSus?.trim() && cartaoSus.length !== 15) {
      throw new BadRequestException('O Cartão SUS deve ter 15 dígitos');
    }

    if (dados.cep?.trim() && cep.length !== 8) {
      throw new BadRequestException('O CEP deve ter 8 dígitos');
    }

    const paciente = this.pacienteRepository.create({
      nome,
      identificador: `${cpf.slice(0, 3)}.${cpf.slice(3, 6)}.${cpf.slice(6, 9)}-${cpf.slice(9)}`,
      email,
      telefone: dados.telefone?.trim() || null,
      dataNascimento: nascimento,
      endereco: dados.endereco?.trim() || null,
      cartaoSus: cartaoSus || null,
      cep: cep || null,
      senhaHash: await hash(dados.senha, 10),
    });

    let salvo: Paciente;

    try {
      salvo = await this.pacienteRepository.save(paciente);
    } catch (erro) {
      if ((erro as { code?: string }).code === '23505') {
        throw new ConflictException('CPF, e-mail ou Cartão SUS já cadastrado');
      }

      throw erro;
    }

    const accessToken = await this.jwtService.signAsync({
      sub: salvo.id,
      tipo: 'paciente',
    });

    return { accessToken, paciente: this.montarPerfil(salvo) };
  }

  // O app informa o token do aparelho para receber as notificações
  async registrarFcmToken(id: number, token: string) {
    const valor = typeof token === 'string' ? token.trim() : '';

    if (!valor || valor.length > 255) {
      throw new BadRequestException('Token de notificação inválido');
    }

    const paciente = await this.buscar(id);

    paciente.fcmToken = valor;
    await this.pacienteRepository.save(paciente);

    return { mensagem: 'Token de notificação registrado' };
  }

  async perfil(id: number) {
    return this.montarPerfil(await this.buscar(id));
  }

  // O atendente redefine a senha do paciente (ex.: quem esqueceu)
  async redefinirSenha(id: number, novaSenha: string) {
    const paciente = await this.buscar(id);

    if (typeof novaSenha !== 'string' || novaSenha.length < 6) {
      throw new BadRequestException('A senha deve ter pelo menos 6 caracteres');
    }

    paciente.senhaHash = await hash(novaSenha, 10);
    await this.pacienteRepository.save(paciente);

    return { mensagem: 'Senha redefinida com sucesso' };
  }

  private async buscar(id: number) {
    const paciente = await this.pacienteRepository.findOne({ where: { id } });

    if (!paciente) {
      throw new NotFoundException('Paciente não encontrado');
    }

    return paciente;
  }

  // Formato da tela "Meu perfil" do app (CPF mascarado, sem hash)
  private montarPerfil(paciente: Paciente) {
    const digitos = paciente.identificador.replace(/\D/g, '');

    return {
      id: paciente.id,
      nome: paciente.nome,
      cpf:
        digitos.length === 11
          ? `***.${digitos.slice(3, 6)}.${digitos.slice(6, 9)}-**`
          : null,
      dataNascimento: paciente.dataNascimento,
      email: paciente.email,
      telefone: paciente.telefone,
      endereco: paciente.endereco,
    };
  }
}
