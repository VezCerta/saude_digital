import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { MemoryRouter } from "react-router";
import { beforeEach, describe, expect, it, vi } from "vitest";
import Login, { meta } from "./login";
import { login } from "@/services/auth";
import { ApiError } from "@/services/api";

vi.mock("@/services/auth", () => ({
  login: vi.fn(),
}));

function abrir() {
  render(
    <MemoryRouter>
      <Login />
    </MemoryRouter>,
  );
}

function preencherEEnviar() {
  fireEvent.change(screen.getByLabelText("E-mail"), {
    target: { value: "atendente@ubs.gov.br" },
  });
  fireEvent.change(screen.getByLabelText("Senha"), { target: { value: "123456" } });
  fireEvent.click(screen.getByRole("button", { name: "Entrar" }));
}

describe("pages/auth/login", () => {
  beforeEach(() => {
    sessionStorage.clear();
    localStorage.clear();
    vi.mocked(login).mockReset();
  });

  it("retorna meta título", () => {
    expect(meta()).toEqual([{ title: "Saúde Digital | Login" }]);
  });

  it("valida campos obrigatórios, formato de e-mail e tamanho mínimo da senha", () => {
    abrir();

    fireEvent.click(screen.getByRole("button", { name: "Entrar" }));
    expect(screen.getByText("Informe seu e-mail.")).toBeInTheDocument();
    expect(screen.getByText("Informe sua senha.")).toBeInTheDocument();

    fireEvent.change(screen.getByLabelText("E-mail"), { target: { value: "invalido" } });
    fireEvent.change(screen.getByLabelText("Senha"), { target: { value: "123" } });
    fireEvent.click(screen.getByRole("button", { name: "Entrar" }));

    expect(screen.getByText("Digite um e-mail válido.")).toBeInTheDocument();
    expect(screen.getByText("A senha deve ter pelo menos 6 caracteres.")).toBeInTheDocument();
  });

  it("alterna a visibilidade da senha", () => {
    abrir();

    const senha = screen.getByLabelText("Senha");
    expect(senha).toHaveAttribute("type", "password");
    fireEvent.click(screen.getByRole("button", { name: "Mostrar senha" }));
    expect(senha).toHaveAttribute("type", "text");
  });

  it("faz login e guarda o token", async () => {
    vi.mocked(login).mockResolvedValue({ accessToken: "token-teste", usuario: {} });
    abrir();

    preencherEEnviar();

    await waitFor(() =>
      expect(login).toHaveBeenCalledWith("atendente@ubs.gov.br", "123456"),
    );
    await waitFor(() => expect(sessionStorage.getItem("token")).toBe("token-teste"));
  });

  it("mostra erro quando o e-mail ou a senha estão errados (401)", async () => {
    vi.mocked(login).mockRejectedValue(new ApiError(401, "não autorizado"));
    abrir();

    preencherEEnviar();

    expect(await screen.findByText("E-mail ou senha inválidos.")).toBeInTheDocument();
  });

  it("mostra mensagem genérica quando o back não responde", async () => {
    vi.mocked(login).mockRejectedValue(new Error("falha de rede"));
    abrir();

    preencherEEnviar();

    expect(
      await screen.findByText("Não foi possível entrar. Tente novamente."),
    ).toBeInTheDocument();
  });
});
