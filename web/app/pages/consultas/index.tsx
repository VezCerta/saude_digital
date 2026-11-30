import { useEffect, useMemo, useState } from "react";
import { useNavigate } from "react-router";
import { MainLayout } from "@/layouts/MainLayout";
import {
  listarConsultas,
  rotuloStatusConsulta,
} from "@/services/consultas";
import { obterProfissionais } from "@/services/fila";
import type { ConsultaAgendada, StatusConsulta } from "@/types/consulta";
import type { Profissional } from "@/types/fila";
import { mascararCpf } from "@/utils/mascaras";

export function meta() {
  return [{ title: "Saúde Digital | Consultas" }];
}

function classeStatus(status: StatusConsulta): string {
  if (status === "EM_ATENDIMENTO") {
    return "bg-blue-100 text-blue-800 dark:bg-blue-950/60 dark:text-blue-300 border border-blue-200 dark:border-blue-900/40";
  }
  if (status === "FINALIZADO") {
    return "bg-emerald-100 text-emerald-800 dark:bg-emerald-950/60 dark:text-emerald-300 border border-emerald-200 dark:border-emerald-900/40";
  }
  if (status === "EM_TRIAGEM") {
    return "bg-amber-100 text-amber-800 dark:bg-amber-950/60 dark:text-amber-300 border border-amber-200 dark:border-amber-900/40";
  }
  return "bg-gray-100 text-gray-700 dark:bg-gray-800 dark:text-gray-300";
}

export default function Consulta() {
  const navigate = useNavigate();

  const [profissionais, setProfissionais] = useState<Profissional[]>([]);
  const [consultas, setConsultas] = useState<ConsultaAgendada[]>([]);
  const [profissionalAtivoId, setProfissionalAtivoId] = useState("");
  const [carregando, setCarregando] = useState(true);
  const [erro, setErro] = useState("");

  async function carregarDados() {
    setCarregando(true);
    setErro("");
    try {
      const [listaProfissionais, listaConsultas] = await Promise.all([
        obterProfissionais(),
        listarConsultas(),
      ]);
      setProfissionais(listaProfissionais);
      setConsultas(listaConsultas);
      setProfissionalAtivoId((atual) => {
        if (atual && listaProfissionais.some((p) => p.id === atual)) {
          return atual;
        }
        return listaProfissionais[0]?.id ?? "";
      });
    } catch (err) {
      console.error(err);
      setErro("Não foi possível carregar as consultas. Tente novamente.");
    } finally {
      setCarregando(false);
    }
  }

  useEffect(() => {
    void carregarDados();
  }, []);

  const consultasAtuais = useMemo(() => {
    if (!profissionalAtivoId) return consultas;
    return consultas.filter(
      (consulta) => consulta.profissionalId === profissionalAtivoId,
    );
  }, [consultas, profissionalAtivoId]);

  function renderizarConteudo() {
    if (carregando) {
      return (
        <div className="py-16 text-center text-gray-500 dark:text-gray-400">
          Carregando consultas...
        </div>
      );
    }

    if (erro) {
      return (
        <div
          role="alert"
          className="flex flex-col items-center gap-3 py-16 text-center text-red-600 dark:text-red-400"
        >
          <p className="text-base font-medium">{erro}</p>
          <button
            type="button"
            onClick={() => {
              void carregarDados();
            }}
            className="cursor-pointer rounded-lg border border-[#005b96] px-4 py-2 text-xs font-semibold text-[#005b96] transition-colors hover:bg-[#eaf3fb] dark:border-blue-400 dark:text-blue-400"
          >
            Tentar novamente
          </button>
        </div>
      );
    }

    if (consultasAtuais.length === 0) {
      return (
        <div className="py-16 text-center text-gray-500 dark:text-gray-400">
          <p className="text-base font-medium">Nenhum paciente nesta lista.</p>
          <p className="mt-1 text-xs text-gray-400">
            Os pacientes aparecerão aqui conforme forem agendados ou triados.
          </p>
        </div>
      );
    }

    return (
      <div className="flex flex-col divide-y divide-gray-100 dark:divide-gray-800">
        {consultasAtuais.map((consulta) => (
          <div
            key={consulta.id}
            className="flex flex-col gap-4 rounded-xl px-3 py-4 transition-colors hover:bg-gray-50/70 md:flex-row md:items-center dark:hover:bg-gray-800/40"
          >
            <div className="flex min-w-18 flex-col items-center justify-center rounded-lg bg-gray-100 px-3 py-2 dark:bg-gray-800">
              <span className="text-xs text-gray-500 dark:text-gray-400">
                Horário
              </span>
              <span className="text-sm font-bold text-gray-800 dark:text-gray-200">
                {consulta.horario}
              </span>
            </div>

            <div className="flex flex-col flex-wrap items-baseline gap-2">
              <h2 className="text-base font-semibold text-gray-900 dark:text-white">
                {consulta.pacienteNome}
              </h2>
              <div className="flex flex-wrap items-center gap-2">
                <span
                  className={`rounded-md px-2 py-0.5 text-[11px] font-medium ${classeStatus(consulta.status)}`}
                >
                  {rotuloStatusConsulta(consulta.status)}
                </span>
                {consulta.pacienteCpf && (
                  <span className="text-xs text-gray-500 dark:text-gray-400">
                    CPF: {mascararCpf(consulta.pacienteCpf)}
                  </span>
                )}
              </div>
            </div>
          </div>
        ))}
      </div>
    );
  }

  return (
    <MainLayout>
      <div className="flex flex-col gap-2">
        <div className="flex justify-end">
          <button
            type="button"
            onClick={() => navigate("/consulta/nova")}
            className="min-w-72 cursor-pointer rounded-2xl bg-[#005b96] p-2.5 font-semibold text-white transition-colors hover:bg-[#00487a]"
          >
            Cadastrar nova consulta
          </button>
        </div>

        <div className="w-full overflow-hidden rounded-2xl border border-[#d4d8e2] bg-white shadow-xs dark:border-gray-800 dark:bg-gray-900">
          <header className="flex justify-between border-b border-[#d4d8e2] bg-[#f8f9fb] p-5 font-bold text-[#434951] dark:border-gray-800 dark:bg-gray-950 dark:text-gray-200">
            <span>CONSULTAS</span>
            <span>{new Date().toLocaleDateString()}</span>
          </header>

          {profissionais.length > 0 && (
            <div className="flex gap-2 overflow-x-auto border-b border-[#d4d8e2] bg-[#f8f9fb] dark:border-gray-800 dark:bg-gray-950">
              {profissionais.map((profissional) => (
                <button
                  key={profissional.id}
                  onClick={() => setProfissionalAtivoId(profissional.id)}
                  type="button"
                  className={`flex cursor-pointer flex-col items-center gap-2 border-b-2 px-5 py-3 transition-all ${
                    profissionalAtivoId === profissional.id
                      ? "border-[#005a9c] bg-white shadow-xs dark:bg-gray-900"
                      : "border-transparent"
                  }`}
                >
                  <span
                    className={`text-sm font-bold dark:text-white ${
                      profissionalAtivoId === profissional.id
                        ? "text-[#005b96]"
                        : ""
                    }`}
                  >
                    {profissional.nome}
                  </span>
                  <p className="text-sm text-gray-500 dark:text-gray-400">
                    {profissional.especialidade.toUpperCase()}
                  </p>
                </button>
              ))}
            </div>
          )}

          <div className="p-6">{renderizarConteudo()}</div>
        </div>

        <span className="text-xs">
          Após o último paciente ser atendido, o registro de fila será
          reiniciado.
        </span>
      </div>
    </MainLayout>
  );
}