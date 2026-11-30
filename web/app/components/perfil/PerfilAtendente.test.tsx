import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { describe, expect, it, vi } from "vitest";
import type { PerfilUsuario } from "@/types/perfil";
import { PerfilAtendente } from "./PerfilAtendente";

const PERFIL: PerfilUsuario = {
  id: 1,
  nome: "Mariana Costa Ferreira",
  email: "mariana.ferreira@example.com",
  cpf: "***.***.***-00",
  dataNascimento: "1992-08-14",
  telefone: "(11) 90000-0000",
  nomeSocial: null,
  perfilAcesso: "atendente",
  vinculo: {
    unidade: "UBS CENTRO",
    funcao: "Atendente",
    matricula: "ATD-0042",
    setor: "Recepção",
  },
};

function montar(props: Partial<Parameters<typeof PerfilAtendente>[0]> = {}) {
  const onSalvar = vi.fn().mockResolvedValue(undefined);
  const onAlterarSenha = vi.fn().mockResolvedValue(undefined);
  render(
    <PerfilAtendente
      perfil={PERFIL}
      onSalvar={onSalvar}
      onAlterarSenha={onAlterarSenha}
      {...props}
    />,
  );
  return { onSalvar, onAlterarSenha };
}

function digitar(rotulo: string, valor: string) {
  fireEvent.change(screen.getByLabelText(rotulo), { target: { value: valor } });
}

const salvar = () =>
  fireEvent.click(screen.getByRole("button", { name: "Salvar alterações" }));

describe("components/perfil/PerfilAtendente", () => {
  it("mostra os dados recebidos e formata a data de nascimento", () => {
    montar();

    expect(screen.getByLabelText("Data de nascimento")).toHaveValue("14/08/1992");
    expect(screen.getByLabelText("CPF")).toHaveValue("***.***.***-00");
    expect(screen.getByLabelText("Nome social (opcional)")).toHaveValue("");
    expect(screen.getByText("Matrícula: ATD-0042")).toBeInTheDocument();
  });

  it("indica os campos não informados", () => {
    montar({ perfil: { ...PERFIL, cpf: null, dataNascimento: null, telefone: null } });

    expect(screen.getByLabelText("CPF")).toHaveValue("Não informado");
    expect(screen.getByLabelText("Data de nascimento")).toHaveValue("Não informado");
    expect(screen.getByLabelText("Telefone com DDD")).toHaveValue("");
  });

  it("envia os dados editados e só então mostra o aviso de sucesso", async () => {
    const { onSalvar } = montar();

    digitar("Nome social (opcional)", "Mari");
    digitar("Telefone com DDD", "88999998888");
    salvar();

    expect(await screen.findByText("Alterações salvas com sucesso.")).toBeInTheDocument();
    expect(onSalvar).toHaveBeenCalledWith({
      nome: PERFIL.nome,
      email: PERFIL.email,
      telefone: "(88) 99999-8888",
      nomeSocial: "Mari",
    });
  });

  it("mostra o erro do salvamento sem aviso de sucesso", async () => {
    montar({ onSalvar: vi.fn().mockRejectedValue(new Error("E-mail já está em uso")) });

    salvar();

    expect(await screen.findByRole("alert")).toHaveTextContent("E-mail já está em uso");
    expect(screen.queryByRole("status")).not.toBeInTheDocument();
  });

  it.each([
    ["Nome completo", " ", "Informe seu nome completo."],
    ["E-mail", "", "Digite um e-mail válido."],
    ["Telefone com DDD", "9999", "Informe o telefone com DDD."],
  ])("não envia quando %s é inválido", (rotulo, valor, mensagem) => {
    const { onSalvar } = montar();

    digitar(rotulo, valor);
    salvar();

    expect(screen.getByRole("alert")).toHaveTextContent(mensagem);
    expect(onSalvar).not.toHaveBeenCalled();
  });

  it("Cancelar restaura os valores originais", () => {
    montar();

    digitar("Nome completo", "Outro nome");
    fireEvent.click(screen.getByRole("button", { name: "Cancelar" }));

    expect(screen.getByLabelText("Nome completo")).toHaveValue(PERFIL.nome);
  });

  it("valida e altera a senha pelo modal", async () => {
    const { onAlterarSenha } = montar();
    fireEvent.click(screen.getByRole("button", { name: "Alterar senha" }));
    const alterar = () => fireEvent.click(screen.getByRole("button", { name: "Alterar" }));

    alterar();
    expect(screen.getByRole("alert")).toHaveTextContent("Informe sua senha atual.");
    digitar("Senha atual", "antiga123");
    digitar("Nova senha", "curta");
    alterar();
    expect(screen.getByRole("alert")).toHaveTextContent("pelo menos 8 caracteres");
    digitar("Nova senha", "novasenha1");
    digitar("Confirmar nova senha", "novasenha2");
    alterar();
    expect(screen.getByRole("alert")).toHaveTextContent("não confere");
    expect(onAlterarSenha).not.toHaveBeenCalled();

    digitar("Confirmar nova senha", "novasenha1");
    alterar();

    expect(await screen.findByText("Senha alterada com sucesso.")).toBeInTheDocument();
    expect(onAlterarSenha).toHaveBeenCalledWith("antiga123", "novasenha1");
    await waitFor(() => expect(screen.queryByRole("dialog")).not.toBeInTheDocument());
  });

  it("mantém o modal aberto quando o back-end recusa a senha", async () => {
    montar({ onAlterarSenha: vi.fn().mockRejectedValue(new Error("Senha atual incorreta")) });
    fireEvent.click(screen.getByRole("button", { name: "Alterar senha" }));

    digitar("Senha atual", "errada");
    digitar("Nova senha", "novasenha1");
    digitar("Confirmar nova senha", "novasenha1");
    fireEvent.click(screen.getByRole("button", { name: "Alterar" }));

    expect(await screen.findByRole("alert")).toHaveTextContent("Senha atual incorreta");
    expect(screen.getByRole("dialog")).toBeInTheDocument();
  });
});
