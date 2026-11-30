import {
  BadRequestException,
  ConflictException,
  Injectable,
} from '@nestjs/common';
import { InjectRepository } from '@nestjs/typeorm';
import { hash } from 'bcryptjs';
import { Repository } from 'typeorm';

import { apenasDigitos, semAcento } from '../comum/texto.js';
import { Paciente } from '../entities/paciente.entity.js';

@Injectable()
export class PacientesService {
  constructor(
    @InjectRepository(Paciente)
    private readonly pacienteRepository: Repository<Paciente>,
  ) {}

  // O atendente cadastra o paciente e já define a senha de acesso ao app
  async criar(dados: {
    nome: string;
    identificador: string;
    telefone?: string;
    email?: string;
    dataNascimento?: string;
    endereco?: string;
    senha?: string;
    cartaoSus?: string;
    cep?: string;
  }) {
    if (dados.senha && dados.senha.length < 6) {
      throw new BadRequestException('A senha deve ter pelo menos 6 caracteres');
    }

    const cartaoSus = apenasDigitos(dados.cartaoSus);
    const cep = apenasDigitos(dados.cep);

    if (dados.cartaoSus?.trim() && cartaoSus.length !== 15) {
      throw new BadRequestException('O Cartão SUS deve ter 15 dígitos');
    }

    if (dados.cep?.trim() && cep.length !== 8) {
      throw new BadRequestException('O CEP deve ter 8 dígitos');
    }

    const paciente = this.pacienteRepository.create({
      nome: dados.nome.trim(),
      identificador: dados.identificador.trim(),
      telefone: dados.telefone?.trim() || null,
      email: dados.email?.trim().toLowerCase() || null,
      dataNascimento: dados.dataNascimento || null,
      endereco: dados.endereco?.trim() || null,
      cartaoSus: cartaoSus || null,
      cep: cep || null,
      senhaHash: dados.senha ? await hash(dados.senha, 10) : null,
    });

    let salvo: Paciente;

    try {
      salvo = await this.pacienteRepository.save(paciente);
    } catch (erro) {
      // 23505 = violação de unicidade no PostgreSQL (CPF, e-mail ou Cartão SUS)
      if ((erro as { code?: string }).code === '23505') {
        throw new ConflictException('CPF, e-mail ou Cartão SUS já cadastrado');
      }

      throw erro;
    }

    salvo.senhaHash = null; // nunca devolver o hash

    return salvo;
  }

  // Lista todos ou filtra por nome, CPF ou Cartão SUS, sem diferenciar
  // acentos nem maiúsculas ("jose" encontra "José")
  async listar(busca?: string) {
    const termo = busca?.trim();
    const todos = await this.pacienteRepository.find({
      order: { nome: 'ASC' },
    });

    if (!termo) {
      return todos;
    }

    const texto = semAcento(termo);
    const digitos = apenasDigitos(termo);

    return todos.filter(
      (paciente) =>
        semAcento(paciente.nome).includes(texto) ||
        semAcento(paciente.identificador).includes(texto) ||
        (digitos !== '' &&
          (apenasDigitos(paciente.identificador).includes(digitos) ||
            apenasDigitos(paciente.cartaoSus).includes(digitos))),
    );
  }
}
