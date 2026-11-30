import { useEffect, useRef, useState, type FormEvent } from "react";
import { Button } from "@/components/ui/Button";
import { CampoTexto } from "@/components/ui/CampoTexto";

interface ModalAlterarSenhaProps {
  aberto: boolean;
  /** Deve rejeitar com um `Error` cuja mensagem será exibida no modal. */
  onConfirmar: (senhaAtual: string, novaSenha: string) => Promise<void>;
  onFechar: () => void;
}

const VAZIO = { atual: "", nova: "", confirmacao: "" };

export function ModalAlterarSenha({
  aberto,
  onConfirmar,
  onFechar,
}: ModalAlterarSenhaProps) {
  const dialogoRef = useRef<HTMLDialogElement>(null);
  const [form, setForm] = useState(VAZIO);
  const [erro, setErro] = useState("");
  const [enviando, setEnviando] = useState(false);

  useEffect(() => {
    const dialogo = dialogoRef.current;
    if (!dialogo) return;

    if (aberto && !dialogo.open) dialogo.showModal();
    if (!aberto && dialogo.open) dialogo.close();
  }, [aberto]);

  // Não deixa senhas digitadas guardadas depois de fechar.
  function fechar() {
    setForm(VAZIO);
    setErro("");
    onFechar();
  }

  function atualizar(campo: keyof typeof VAZIO, valor: string) {
    setForm((f) => ({ ...f, [campo]: valor }));
    setErro("");
  }

  function validar(): string {
    if (!form.atual) return "Informe sua senha atual.";
    if (form.nova.length < 8) return "A nova senha deve ter pelo menos 8 caracteres.";
    if (form.nova !== form.confirmacao) return "A confirmação não confere com a nova senha.";
    return "";
  }

  async function handleSubmit(e: FormEvent) {
    e.preventDefault();
    const invalido = validar();
    if (invalido) {
      setErro(invalido);
      return;
    }

    setEnviando(true);
    try {
      await onConfirmar(form.atual, form.nova);
      fechar();
    } catch (err) {
      setErro(err instanceof Error ? err.message : "Não foi possível alterar a senha.");
    } finally {
      setEnviando(false);
    }
  }

  return (
    <dialog
      ref={dialogoRef}
      onClose={fechar}
      aria-labelledby="modal-senha-titulo"
      className="m-auto w-full max-w-md rounded-xl bg-white p-6 text-gray-900 shadow-xl backdrop:bg-black/50 dark:bg-gray-900 dark:text-gray-100"
    >
      <h2 id="modal-senha-titulo" className="text-xl font-bold">
        Alterar senha
      </h2>

      <form onSubmit={handleSubmit} noValidate className="mt-4 flex flex-col gap-4">
        <CampoTexto
          rotulo="Senha atual"
          type="password"
          autoComplete="current-password"
          value={form.atual}
          onChange={(e) => atualizar("atual", e.target.value)}
        />
        <CampoTexto
          rotulo="Nova senha"
          type="password"
          autoComplete="new-password"
          value={form.nova}
          onChange={(e) => atualizar("nova", e.target.value)}
        />
        <CampoTexto
          rotulo="Confirmar nova senha"
          type="password"
          autoComplete="new-password"
          value={form.confirmacao}
          onChange={(e) => atualizar("confirmacao", e.target.value)}
        />

        {erro && (
          <p role="alert" className="text-sm text-red-600 dark:text-red-400">
            {erro}
          </p>
        )}

        <div className="mt-2 flex justify-end gap-3">
          <Button variant="outline" onClick={fechar} disabled={enviando}>
            Cancelar
          </Button>
          <Button type="submit" variant="brand" disabled={enviando}>
            {enviando ? "Alterando..." : "Alterar"}
          </Button>
        </div>
      </form>
    </dialog>
  );
}
