/**
 * Perfil do atendente logado (`/auth/me` e `/auth/senha`).
 */
import type { DadosEditaveisPerfil, PerfilUsuario } from "@/types/perfil";
import { ApiError, apiClient } from "./api";
import { obterToken } from "./auth";

function autorizacao(): Record<string, string> {
  const token = obterToken();
  return token ? { Authorization: `Bearer ${token}` } : {};
}

export function obterPerfil() {
  return apiClient<PerfilUsuario>("/auth/me", { headers: autorizacao() });
}

export function atualizarPerfil(dados: DadosEditaveisPerfil) {
  return apiClient<PerfilUsuario>("/auth/me", {
    method: "PATCH",
    headers: autorizacao(),
    body: JSON.stringify(dados),
  });
}

export function alterarSenha(senhaAtual: string, novaSenha: string) {
  return apiClient<{ mensagem: string }>("/auth/senha", {
    method: "PATCH",
    headers: autorizacao(),
    body: JSON.stringify({ senhaAtual, novaSenha }),
  });
}

/** Usa a mensagem enviada pelo back-end, quando houver. */
export function mensagemDeErro(erro: unknown, padrao: string): string {
  if (erro instanceof ApiError) {
    const mensagem = (erro.data as { message?: unknown } | null | undefined)
      ?.message;
    // Erros 5xx trazem textos genéricos em inglês ("Internal server error").
    if (erro.status < 500 && typeof mensagem === "string") return mensagem;
  }
  return padrao;
}
