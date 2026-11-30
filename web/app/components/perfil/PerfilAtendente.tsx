import { useEffect, useState, type FormEvent, type ReactNode } from "react";
import { CampoTexto } from "@/components/ui/CampoTexto";
import { AvisoSucesso } from "@/components/ui/AvisoSucesso";
import { ModalAlterarSenha } from "./ModalAlterarSenha";
import { apenasDigitos, mascararTelefone } from "@/utils/mascaras";
import type { DadosEditaveisPerfil, PerfilUsuario } from "@/types/perfil";
import { cn } from "@/utils";

type Props = {
  perfil: PerfilUsuario;
  /** Deve rejeitar com um `Error` cuja mensagem será exibida no formulário. */
  onSalvar: (dados: DadosEditaveisPerfil) => Promise<void>;
  onAlterarSenha: (senhaAtual: string, novaSenha: string) => Promise<void>;
};

const EMAIL_REGEX = /^[^\s@]+@[^\s@.]+(?:\.[^\s@.]+)+$/;

function paraFormulario(perfil: PerfilUsuario): DadosEditaveisPerfil {
  return {
    nome: perfil.nome,
    email: perfil.email,
    telefone: mascararTelefone(perfil.telefone ?? ""),
    nomeSocial: perfil.nomeSocial ?? "",
  };
}

/** "1992-08-14" -> "14/08/1992", sem `Date` para o fuso não mudar o dia. */
function formatarNascimento(data: string | null): string {
  if (!data) return "Não informado";
  const [ano, mes, dia] = data.slice(0, 10).split("-");
  return `${dia}/${mes}/${ano}`;
}

function validar({ nome, email, telefone }: DadosEditaveisPerfil): string {
  if (!nome.trim()) return "Informe seu nome completo.";
  if (!EMAIL_REGEX.test(email.trim())) return "Digite um e-mail válido.";
  const digitos = apenasDigitos(telefone).length;
  if (digitos > 0 && digitos < 10) return "Informe o telefone com DDD.";
  return "";
}

export function PerfilAtendente({ perfil, onSalvar, onAlterarSenha }: Props) {
  const { vinculo } = perfil;
  const [form, setForm] = useState(() => paraFormulario(perfil));
  const [erro, setErro] = useState("");
  const [salvando, setSalvando] = useState(false);
  const [modalSenhaAberto, setModalSenhaAberto] = useState(false);
  const [aviso, setAviso] = useState("");

  // Reflete no formulário o que o back-end devolveu (ex.: e-mail normalizado).
  // É feito durante a renderização para o formulário nunca ficar defasado.
  const [perfilExibido, setPerfilExibido] = useState(perfil);
  if (perfil !== perfilExibido) {
    setPerfilExibido(perfil);
    setForm(paraFormulario(perfil));
  }

  // Esconde o aviso de sucesso depois de 3 segundos
  useEffect(() => {
    if (!aviso) return;
    const timer = setTimeout(() => setAviso(""), 3000);
    return () => clearTimeout(timer);
  }, [aviso]);

  function atualizar(campo: keyof DadosEditaveisPerfil, valor: string) {
    setForm((f) => ({ ...f, [campo]: valor }));
    setErro("");
  }

  function cancelar() {
    setForm(paraFormulario(perfil));
    setErro("");
  }

  async function handleSubmit(e: FormEvent) {
    e.preventDefault();
    const invalido = validar(form);
    if (invalido) {
      setErro(invalido);
      return;
    }

    setErro("");
    setAviso("");
    setSalvando(true);
    try {
      await onSalvar(form);
      setAviso("Alterações salvas com sucesso.");
    } catch (err) {
      setErro(err instanceof Error ? err.message : "Não foi possível salvar.");
    } finally {
      setSalvando(false);
    }
  }

  async function confirmarSenha(senhaAtual: string, novaSenha: string) {
    await onAlterarSenha(senhaAtual, novaSenha);
    setAviso("Senha alterada com sucesso.");
  }

  return (
    <div className="mx-auto w-full max-w-6xl p-6 text-gray-900 dark:text-gray-100">
      <h1 className="text-2xl font-bold">Meu perfil</h1>
      <p className="mt-1 mb-6 text-sm text-gray-500 dark:text-gray-400">
        Consulte seu vínculo com a unidade e mantenha seus dados de contato atualizados.
      </p>

      {/* Cabeçalho do perfil */}
      <section className="mb-6 flex flex-col gap-4 rounded-lg border border-gray-200 bg-white p-5 sm:flex-row sm:items-center sm:justify-between dark:border-gray-700 dark:bg-gray-900">
        <div className="flex items-center gap-4">
          <Avatar nome={perfil.nome} />
          <div>
            <h2 className="text-lg font-semibold">{perfil.nome}</h2>
            <p className="text-sm text-gray-700 dark:text-gray-300">
              {vinculo.funcao} · {vinculo.setor}
            </p>
            <p className="mt-1 text-xs text-gray-500 dark:text-gray-400">
              Perfil de acesso: {perfil.perfilAcesso}
            </p>
          </div>
        </div>

        <div className="border-t border-gray-200 pt-3 sm:border-t-0 sm:border-l sm:pt-0 sm:pl-6 dark:border-gray-700">
          <p className="text-xs text-gray-500 dark:text-gray-400">Unidade de atendimento</p>
          <p className="text-sm font-semibold">{vinculo.unidade}</p>
          <p className="text-xs text-gray-500 dark:text-gray-400">
            Matrícula: {vinculo.matricula}
          </p>
        </div>
      </section>

      <div className="grid gap-6 lg:grid-cols-[1fr_340px]">
        {/* Dados pessoais */}
        <Painel
          titulo="Dados pessoais e de contato"
          subtitulo="Edite as informações abaixo e salve suas alterações."
        >
          <form onSubmit={handleSubmit} noValidate>
            <div className="grid gap-4 sm:grid-cols-2">
              <CampoTexto
                rotulo="Nome completo"
                maxLength={150}
                className="sm:col-span-2"
                value={form.nome}
                onChange={(e) => atualizar("nome", e.target.value)}
              />

              <div className="relative">
                <CampoTexto rotulo="CPF" value={perfil.cpf ?? "Não informado"} readOnly />
                <IconeCadeado className="absolute right-4 bottom-4.25" />
              </div>
              <div className="relative">
                <CampoTexto
                  rotulo="Data de nascimento"
                  value={formatarNascimento(perfil.dataNascimento)}
                  readOnly
                />
                <IconeCadeado className="absolute right-4 bottom-4.25" />
              </div>

              <CampoTexto
                rotulo="E-mail"
                type="email"
                maxLength={150}
                className="sm:col-span-2"
                value={form.email}
                onChange={(e) => atualizar("email", e.target.value)}
              />
              <CampoTexto
                rotulo="Telefone com DDD"
                type="tel"
                inputMode="tel"
                value={form.telefone}
                onChange={(e) => atualizar("telefone", mascararTelefone(e.target.value))}
              />
              <CampoTexto
                rotulo="Nome social (opcional)"
                maxLength={100}
                value={form.nomeSocial}
                onChange={(e) => atualizar("nomeSocial", e.target.value)}
              />
            </div>

            <p className="mt-4 text-xs text-gray-500 dark:text-gray-400">
              CPF e data de nascimento são somente leitura. Para corrigir, procure o
              responsável pela unidade.
            </p>

            {erro && (
              <p role="alert" className="mt-4 text-sm text-red-600 dark:text-red-400">
                {erro}
              </p>
            )}

            <div className="mt-5 flex items-center justify-end gap-3 border-t border-gray-200 pt-4 dark:border-gray-700">
              <button
                type="button"
                onClick={cancelar}
                disabled={salvando}
                className="h-10 rounded-lg border border-gray-300 bg-white px-4 text-sm font-medium hover:bg-gray-50 dark:border-gray-700 dark:bg-gray-900 dark:hover:bg-gray-800"
              >
                Cancelar
              </button>
              <button
                type="submit"
                disabled={salvando}
                className="disabled:cursor-wait disabled:opacity-70 inline-flex h-10 items-center gap-2 rounded-lg bg-[#005b96] px-4 text-sm font-semibold text-white hover:bg-[#004a7a]"
              >
                <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" strokeWidth="2.5" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
                  <path d="M5 12l5 5L20 7" />
                </svg>
                {salvando ? "Salvando..." : "Salvar alterações"}
              </button>
            </div>
          </form>
        </Painel>

        {/* Coluna lateral */}
        <div className="flex flex-col gap-6">
          <Painel
            titulo="Vínculo profissional"
            subtitulo="Informações do seu cadastro na unidade."
          >
            <dl className="grid grid-cols-2 gap-x-4 gap-y-4 text-sm">
              <Info rotulo="Unidade" valor={vinculo.unidade} className="col-span-2" />
              <Info rotulo="Função" valor={vinculo.funcao} />
              <Info rotulo="Matrícula" valor={vinculo.matricula} />
              <Info rotulo="Setor" valor={vinculo.setor} className="col-span-2" />
            </dl>
            <p className="mt-4 flex items-start gap-2 border-t border-gray-200 pt-3 text-xs text-gray-500 dark:border-gray-700 dark:text-gray-400">
              <IconeCadeado className="mt-0.5" />O vínculo é definido pela unidade e não
              pode ser alterado neste perfil.
            </p>
          </Painel>

          <Painel titulo="Segurança da conta" subtitulo="Cuide do acesso à sua conta.">
            <p className="text-sm text-gray-600 dark:text-gray-300">
              Use uma senha exclusiva e não compartilhe suas credenciais.
            </p>
            <button
              type="button"
              onClick={() => setModalSenhaAberto(true)}
              className="mt-4 inline-flex h-10 items-center gap-2 rounded-lg border border-gray-300 bg-white px-4 text-sm font-medium text-[#005b96] hover:bg-gray-50 dark:border-gray-700 dark:bg-gray-900 dark:text-blue-300 dark:hover:bg-gray-800"
            >
              <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
                <circle cx="8" cy="15" r="4" />
                <path d="M11 12l9-9M16 7l3 3" />
              </svg>
              Alterar senha
            </button>
          </Painel>
        </div>
      </div>

      <p className="mt-8 flex items-center gap-2 text-xs text-gray-500 dark:text-gray-400">
        <svg viewBox="0 0 24 24" width="12" height="12" fill="none" stroke="currentColor" strokeWidth="2" aria-hidden="true">
          <circle cx="12" cy="12" r="9" />
          <path d="M12 8v.01M12 11v5" />
        </svg>
        Ambiente de demonstração. Todos os dados deste perfil são fictícios.
      </p>

      <ModalAlterarSenha
        aberto={modalSenhaAberto}
        onConfirmar={confirmarSenha}
        onFechar={() => setModalSenhaAberto(false)}
      />
      <AvisoSucesso visivel={Boolean(aviso)} mensagem={aviso} />
    </div>
  );
}

/* ---------- Peças internas ---------- */

function Painel({
  titulo,
  subtitulo,
  children,
}: {
  titulo: string;
  subtitulo: string;
  children: ReactNode;
}) {
  return (
    <section className="overflow-hidden rounded-lg border border-gray-200 bg-white dark:border-gray-700 dark:bg-gray-900">
      <header className="border-b border-gray-200 bg-gray-50 px-5 py-3 dark:border-gray-700 dark:bg-gray-800/60">
        <h2 className="text-sm font-semibold">{titulo}</h2>
        <p className="text-xs text-gray-500 dark:text-gray-400">{subtitulo}</p>
      </header>
      <div className="p-5">{children}</div>
    </section>
  );
}

function Info({
  rotulo,
  valor,
  className,
}: {
  rotulo: string;
  valor: string;
  className?: string;
}) {
  return (
    <div className={className}>
      <dt className="text-xs text-gray-500 dark:text-gray-400">{rotulo}</dt>
      <dd className="font-semibold">{valor}</dd>
    </div>
  );
}

function Avatar({ nome }: { nome: string }) {
  const iniciais = nome
    .split(" ")
    .filter(Boolean)
    .slice(0, 2)
    .map((p) => p[0])
    .join("")
    .toUpperCase();

  return (
    <span
      aria-hidden="true"
      className="grid size-16 place-items-center rounded-full bg-blue-100 text-lg font-semibold text-[#005b96] dark:bg-blue-950 dark:text-blue-200"
    >
      {iniciais}
    </span>
  );
}

function IconeCadeado({ className }: { className?: string }) {
  return (
    <svg
      viewBox="0 0 24 24"
      width="14"
      height="14"
      fill="none"
      stroke="currentColor"
      strokeWidth="2"
      strokeLinecap="round"
      strokeLinejoin="round"
      className={cn("shrink-0 text-gray-400", className)}
      aria-hidden="true"
    >
      <rect x="4" y="11" width="16" height="10" rx="2" />
      <path d="M8 11V7a4 4 0 0 1 8 0v4" />
    </svg>
  );
}