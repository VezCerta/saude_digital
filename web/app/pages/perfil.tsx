import { useCallback, useEffect, useState } from "react";
import { useNavigate } from "react-router";
import { MainLayout } from "@/layouts/MainLayout";
import { PerfilAtendente } from "@/components/perfil/PerfilAtendente";
import { Button } from "@/components/ui/Button";
import { ApiError } from "@/services/api";
import {
  alterarSenha,
  atualizarPerfil,
  mensagemDeErro,
  obterPerfil,
} from "@/services/perfil";
import type { DadosEditaveisPerfil, PerfilUsuario } from "@/types/perfil";

export function meta() {
  return [{ title: "Saúde Digital | Meu perfil" }];
}

export default function Perfil() {
  return (
    <MainLayout>
      <ConteudoPerfil />
    </MainLayout>
  );
}

// Fica dentro do MainLayout: a API só é chamada quando há um token.
function ConteudoPerfil() {
  const navigate = useNavigate();
  const [perfil, setPerfil] = useState<PerfilUsuario | null>(null);
  const [erro, setErro] = useState("");

  // Token ausente ou expirado (o apiClient já o apaga): volta para o login
  const tratarErro = useCallback(
    (err: unknown, padrao: string) => {
      if (err instanceof ApiError && err.status === 401) {
        navigate("/", { replace: true });
      }
      return mensagemDeErro(err, padrao);
    },
    [navigate],
  );

  const carregar = useCallback(async () => {
    setErro("");
    try {
      setPerfil(await obterPerfil());
    } catch (err) {
      setErro(tratarErro(err, "Não foi possível carregar seu perfil."));
    }
  }, [tratarErro]);

  useEffect(() => {
    carregar();
  }, [carregar]);

  async function salvar(dados: DadosEditaveisPerfil) {
    try {
      setPerfil(await atualizarPerfil(dados));
    } catch (err) {
      throw new Error(tratarErro(err, "Não foi possível salvar as alterações."));
    }
  }

  async function trocarSenha(senhaAtual: string, novaSenha: string) {
    try {
      await alterarSenha(senhaAtual, novaSenha);
    } catch (err) {
      throw new Error(tratarErro(err, "Não foi possível alterar a senha."));
    }
  }

  if (perfil) {
    return (
      <PerfilAtendente
        perfil={perfil}
        onSalvar={salvar}
        onAlterarSenha={trocarSenha}
      />
    );
  }

  return (
    <div className="mx-auto w-full max-w-6xl p-6">
      <h1 className="text-2xl font-bold">Meu perfil</h1>
      {erro ? (
        <div className="mt-4 flex flex-col items-start gap-3">
          <p role="alert" className="text-sm text-red-600 dark:text-red-400">
            {erro}
          </p>
          <Button variant="brand" onClick={carregar}>
            Tentar novamente
          </Button>
        </div>
      ) : (
        <p role="status" className="mt-4 text-sm text-gray-500 dark:text-gray-400">
          Carregando perfil...
        </p>
      )}
    </div>
  );
}
