import type { Route } from "./+types/saidas";
import { useCallback, useEffect, useRef, useState } from "react";
import { useNavigate } from "react-router";
import { MainLayout } from "@/layouts/MainLayout";
import { Breadcrumb } from "@/components/ui/Breadcrumb";
import { AvisoSucesso } from "@/components/ui/AvisoSucesso";
import { AbasProfissionais } from "@/components/fila/AbasProfissionais";
import { ListaSolicitacoes } from "@/components/saidas/ListaSolicitacoes";
import { ApiError } from "@/services/api";
import { limparToken } from "@/services/auth";
import { obterProfissionais } from "@/services/fila";
import {
  aceitarSolicitacao,
  listarSolicitacoes,
  solicitacoesDoProfissional,
} from "@/services/solicitacoes";
import type { Profissional } from "@/types/fila";
import type { SolicitacaoSaida } from "@/types/solicitacao";

export function meta({}: Route.MetaArgs) {
  return [
    { title: "Saúde Digital - Solicitações de saída" },
    {
      name: "description",
      content: "Solicitações de saída da fila feitas pelos pacientes",
    },
  ];
}

/** Erro 401 = token ausente ou vencido: é preciso entrar de novo. */
function sessaoExpirou(erro: unknown): boolean {
  return erro instanceof ApiError && erro.status === 401;
}

export default function Saidas() {
  const navigate = useNavigate();
  const [profissionais, setProfissionais] = useState<Profissional[]>([]);
  const [solicitacoes, setSolicitacoes] = useState<SolicitacaoSaida[]>([]);
  const [profissionalAtivoId, setProfissionalAtivoId] = useState("");
  const [carregando, setCarregando] = useState(true);
  const [erro, setErro] = useState("");
  const [erroAceitar, setErroAceitar] = useState("");
  const [avisoVisivel, setAvisoVisivel] = useState(false);
  const [tentativa, setTentativa] = useState(0);
  // Evita dois cliques seguidos aceitarem o mesmo pedido duas vezes.
  const aceitandoRef = useRef(false);

  const voltarParaLogin = useCallback(() => {
    limparToken();
    navigate("/", { replace: true });
  }, [navigate]);

  // Carrega os profissionais (abas) e os pedidos pendentes do backend.
  useEffect(() => {
    let ativo = true;

    async function carregar() {
      setCarregando(true);
      setErro("");

      const [resProfissionais, resSolicitacoes] = await Promise.allSettled([
        obterProfissionais(),
        listarSolicitacoes(),
      ]);
      if (!ativo) return;

      if (
        resSolicitacoes.status === "rejected" &&
        sessaoExpirou(resSolicitacoes.reason)
      ) {
        voltarParaLogin();
        return;
      }

      const motivos: unknown[] = [];
      if (resProfissionais.status === "rejected") {
        motivos.push(resProfissionais.reason);
      }
      if (resSolicitacoes.status === "rejected") {
        motivos.push(resSolicitacoes.reason);
      }

      if (
        resProfissionais.status === "rejected" ||
        resSolicitacoes.status === "rejected"
      ) {
        console.error("Erro ao carregar solicitações de saída:", ...motivos);
        setErro("Não foi possível carregar as solicitações de saída.");
        setCarregando(false);
        return;
      }

      const lista = resProfissionais.value;
      setProfissionais(lista);
      setSolicitacoes(resSolicitacoes.value);
      setProfissionalAtivoId((atual) =>
        lista.some((profissional) => profissional.id === atual)
          ? atual
          : (lista[0]?.id ?? ""),
      );
      setCarregando(false);
    }

    void carregar();
    return () => {
      ativo = false;
    };
  }, [tentativa, voltarParaLogin]);

  // Esconde o aviso de sucesso depois de 3 segundos.
  useEffect(() => {
    if (!avisoVisivel) return;
    const temporizador = window.setTimeout(() => setAvisoVisivel(false), 3000);
    return () => window.clearTimeout(temporizador);
  }, [avisoVisivel]);

  const doProfissional = solicitacoesDoProfissional(
    solicitacoes,
    profissionalAtivoId,
  );

  /** Busca a lista de novo no backend (pega pedidos novos e confirma o estado). */
  async function atualizarSolicitacoes() {
    try {
      setSolicitacoes(await listarSolicitacoes());
    } catch (err) {
      if (sessaoExpirou(err)) {
        voltarParaLogin();
        return;
      }
      console.error("Erro ao atualizar solicitações de saída:", err);
    }
  }

  async function aceitar(solicitacao: SolicitacaoSaida) {
    if (aceitandoRef.current) return;
    aceitandoRef.current = true;
    setErroAceitar("");

    try {
      await aceitarSolicitacao(solicitacao.id);
      setSolicitacoes((atual) =>
        atual.filter((item) => item.id !== solicitacao.id),
      );
      setAvisoVisivel(true);
      await atualizarSolicitacoes();
    } catch (err) {
      if (sessaoExpirou(err)) {
        voltarParaLogin();
        return;
      }
      if (err instanceof ApiError && (err.status === 400 || err.status === 404)) {
        // Já foi aceita (por outro atendente) ou não existe mais.
        setErroAceitar("Esta solicitação não está mais disponível.");
        await atualizarSolicitacoes();
        return;
      }
      console.error("Erro ao aceitar solicitação de saída:", err);
      setErroAceitar("Não foi possível aceitar a solicitação. Tente novamente.");
    } finally {
      aceitandoRef.current = false;
    }
  }

  return (
    <MainLayout>
      <div className="flex flex-col gap-6">
        <Breadcrumb itens={[{ rotulo: "Solicitações de saída" }]} />

        {carregando ? (
          <section className="rounded-xl border border-[#c0c6d0] bg-white px-6 py-12 text-center text-gray-600 dark:border-blue-600 dark:bg-gray-900 dark:text-gray-400">
            Carregando solicitações de saída...
          </section>
        ) : erro ? (
          <section
            role="alert"
            className="flex flex-col items-center gap-3 rounded-xl border border-[#c0c6d0] bg-white px-6 py-12 text-center text-red-600 dark:border-blue-600 dark:bg-gray-900 dark:text-red-400"
          >
            <p className="text-base font-medium">{erro}</p>
            <button
              type="button"
              onClick={() => setTentativa((atual) => atual + 1)}
              className="cursor-pointer rounded-lg border border-[#005b96] px-4 py-2 text-xs font-semibold text-[#005b96] transition-colors hover:bg-[#eaf3fb] dark:border-blue-400 dark:text-blue-400"
            >
              Tentar novamente
            </button>
          </section>
        ) : (
          <section className="overflow-hidden rounded-xl border border-[#c0c6d0] bg-white dark:border-blue-600 dark:bg-gray-900">
            <AbasProfissionais
              profissionais={profissionais}
              ativoId={profissionalAtivoId}
              onSelecionar={setProfissionalAtivoId}
            />
            {erroAceitar && (
              <p
                role="alert"
                className="border-t border-gray-200 px-6 py-3 text-sm font-medium text-red-600 dark:border-gray-800 dark:text-red-400"
              >
                {erroAceitar}
              </p>
            )}
            <ListaSolicitacoes
              solicitacoes={doProfissional}
              onAceitar={aceitar}
            />
          </section>
        )}
      </div>

      <AvisoSucesso visivel={avisoVisivel} mensagem="Pedido de saída aceito." />
    </MainLayout>
  );
}
