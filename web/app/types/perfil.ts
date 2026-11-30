/** Resposta de `GET /auth/me` e `PATCH /auth/me`. */
export interface PerfilUsuario {
  id: number;
  nome: string;
  email: string;
  /** Já vem mascarado do back-end (ex.: "***.***.***-00"). */
  cpf: string | null;
  /** Formato AAAA-MM-DD. */
  dataNascimento: string | null;
  telefone: string | null;
  nomeSocial: string | null;
  perfilAcesso: string;
  vinculo: {
    unidade: string;
    funcao: string;
    matricula: string;
    setor: string;
  };
}

/** Campos aceitos por `PATCH /auth/me`. */
export interface DadosEditaveisPerfil {
  nome: string;
  email: string;
  telefone: string;
  nomeSocial: string;
}
