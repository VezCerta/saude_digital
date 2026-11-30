import { fireEvent, render, screen } from "@testing-library/react";
import { MemoryRouter, Route, Routes } from "react-router";
import { describe, expect, it, vi } from "vitest";
import Perfil from "./perfil";

const PERFIL = {
  id: 1,
  nome: "Mariana Costa Ferreira",
  email: "mariana.ferreira@example.com",
  cpf: "***.***.***-00",
  dataNascimento: "1992-08-14",
  telefone: "(11) 90000-0000",
  nomeSocial: "Mariana",
  perfilAcesso: "atendente",
  vinculo: {
    unidade: "UBS CENTRO",
    funcao: "Atendente",
    matricula: "ATD-0042",
    setor: "Recepção",
  },
};

const json = (corpo: unknown, status = 200) =>
  new Response(JSON.stringify(corpo), { status });

function montar(...respostas: Response[]) {
  const fetchMock = vi.fn();
  respostas.forEach((r) => fetchMock.mockResolvedValueOnce(r));
  vi.stubGlobal("fetch", fetchMock);
  render(
    <MemoryRouter initialEntries={["/perfil"]}>
      <Routes>
        <Route path="/" element={<div>Tela de Login</div>} />
        <Route path="/perfil" element={<Perfil />} />
      </Routes>
    </MemoryRouter>,
  );
  return fetchMock;
}

describe("pages/perfil", () => {
  it("carrega o perfil do usuário logado com o token", async () => {
    const fetchMock = montar(json(PERFIL));

    expect(await screen.findByDisplayValue(PERFIL.email)).toBeInTheDocument();
    const [url, init] = fetchMock.mock.calls[0];
    expect(url).toMatch(/\/auth\/me$/);
    expect((init.headers as Headers).get("Authorization")).toBe("Bearer token-teste");
  });

  it("salva com PATCH e exibe o que o back-end devolveu", async () => {
    const fetchMock = montar(json(PERFIL), json({ ...PERFIL, nome: "Mariana Silva" }));
    await screen.findByDisplayValue(PERFIL.email);

    fireEvent.change(screen.getByLabelText("Nome completo"), {
      target: { value: "  Mariana Silva  " },
    });
    fireEvent.click(screen.getByRole("button", { name: "Salvar alterações" }));

    expect(await screen.findByRole("heading", { name: "Mariana Silva" })).toBeInTheDocument();
    expect(screen.getByLabelText("Nome completo")).toHaveValue("Mariana Silva");
    expect(fetchMock.mock.calls[1][1].method).toBe("PATCH");
  });

  it("mostra a mensagem do back-end quando o salvamento falha", async () => {
    montar(json(PERFIL), json({ message: "E-mail já está em uso" }, 409));
    await screen.findByDisplayValue(PERFIL.email);

    fireEvent.click(screen.getByRole("button", { name: "Salvar alterações" }));

    expect(await screen.findByRole("alert")).toHaveTextContent("E-mail já está em uso");
  });

  it("envia a troca de senha para /auth/senha", async () => {
    const fetchMock = montar(json(PERFIL), json({ mensagem: "ok" }));
    await screen.findByDisplayValue(PERFIL.email);
    fireEvent.click(screen.getByRole("button", { name: "Alterar senha" }));

    for (const [rotulo, valor] of [
      ["Senha atual", "antiga123"],
      ["Nova senha", "novasenha1"],
      ["Confirmar nova senha", "novasenha1"],
    ]) {
      fireEvent.change(screen.getByLabelText(rotulo), { target: { value: valor } });
    }
    fireEvent.click(screen.getByRole("button", { name: "Alterar" }));

    expect(await screen.findByText("Senha alterada com sucesso.")).toBeInTheDocument();
    const [url, init] = fetchMock.mock.calls[1];
    expect(url).toMatch(/\/auth\/senha$/);
    expect(JSON.parse(init.body)).toEqual({ senhaAtual: "antiga123", novaSenha: "novasenha1" });
  });

  it("permite tentar de novo quando o carregamento falha", async () => {
    montar(json({ message: "Internal server error" }, 500), json(PERFIL));

    expect(await screen.findByRole("alert")).toHaveTextContent(
      "Não foi possível carregar seu perfil.",
    );
    fireEvent.click(screen.getByRole("button", { name: "Tentar novamente" }));

    expect(await screen.findByDisplayValue(PERFIL.email)).toBeInTheDocument();
  });

  it("volta para o login quando o token expirou", async () => {
    montar(json({ message: "Token inválido ou expirado" }, 401));

    expect(await screen.findByText("Tela de Login")).toBeInTheDocument();
    expect(localStorage.getItem("token")).toBeNull();
  });
});
