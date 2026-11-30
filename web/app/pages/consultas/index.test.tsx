import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import {
  cleanup,
  fireEvent,
  render,
  screen,
  waitFor,
} from "@testing-library/react";
import { MemoryRouter } from "react-router";
import Consulta, { meta } from "./index";

const mockProfissionais = [
  { id: 1, nome: "Dr. Carlos Eduardo", cargo: "Clínico Geral" },
  { id: 2, nome: "Dra. Luiza Freitas", cargo: "Pediatria" },
];

const mockConsultas = [
  {
    id: 1,
    status: "AGUARDANDO",
    horario: "2026-11-30T11:30:00Z",
    paciente: { nome: "Maria Aparecida Silva", cpf: "12345678901" },
    profissional: { id: 1, nome: "Dr. Carlos Eduardo" },
  },
  {
    id: 2,
    status: "EM_ATENDIMENTO",
    horario: "2026-11-30T12:00:00Z",
    paciente: { nome: "João Pedro Santos", cpf: "98765432100" },
    profissional: { id: 1, nome: "Dr. Carlos Eduardo" },
  },
  {
    id: 3,
    status: "EM_TRIAGEM",
    horario: "2026-11-30T12:15:00Z",
    paciente: { nome: "Ana Beatriz Souza" },
    profissional: { id: 1, nome: "Dr. Carlos Eduardo" },
  },
  {
    id: 4,
    status: "FINALIZADO",
    horario: "2026-11-30T12:30:00Z",
    paciente: { nome: "Roberto Lima" },
    profissional: { id: 1, nome: "Dr. Carlos Eduardo" },
  },
];

describe("pages/consultas", () => {
  beforeEach(() => {
    vi.restoreAllMocks();
  });

  afterEach(() => {
    cleanup();
    vi.restoreAllMocks();
  });

  it("renderiza consultas da API, alterna abas de profissionais e navega para nova consulta", async () => {
    expect(meta()).toEqual([{ title: "Saúde Digital | Consultas" }]);

    vi.spyOn(globalThis, "fetch").mockImplementation(async (url) => {
      if (String(url).includes("/fila/profissionais")) {
        return { ok: true, json: async () => mockProfissionais } as Response;
      }
      return { ok: true, json: async () => mockConsultas } as Response;
    });

    render(
      <MemoryRouter>
        <Consulta />
      </MemoryRouter>,
    );

    expect(screen.getByText(/Carregando consultas/i)).toBeInTheDocument();

    await waitFor(() => {
      expect(screen.getByText("Maria Aparecida Silva")).toBeInTheDocument();
    });

    expect(screen.getByText("Dr. Carlos Eduardo")).toBeInTheDocument();
    expect(screen.getByText("Aguardando")).toBeInTheDocument();
    expect(screen.getByText("Em atendimento")).toBeInTheDocument();
    expect(screen.getByText("Em triagem")).toBeInTheDocument();
    expect(screen.getByText("Finalizado")).toBeInTheDocument();

    fireEvent.click(screen.getByText("Dra. Luiza Freitas"));
    expect(screen.getByText(/Nenhum paciente nesta lista/i)).toBeInTheDocument();

    fireEvent.click(
      screen.getByRole("button", { name: /Cadastrar nova consulta/i }),
    );
  });

  it("exibe erro ao falhar carregamento e permite tentar novamente", async () => {
    const consoleSpy = vi.spyOn(console, "error").mockImplementation(() => {});
    const fetchSpy = vi
      .spyOn(globalThis, "fetch")
      .mockRejectedValueOnce(new Error("Falha de rede"))
      .mockRejectedValueOnce(new Error("Falha de rede"))
      .mockResolvedValueOnce({
        ok: true,
        json: async () => [],
      } as Response)
      .mockResolvedValueOnce({
        ok: true,
        json: async () => [],
      } as Response);

    render(
      <MemoryRouter>
        <Consulta />
      </MemoryRouter>,
    );

    await waitFor(() => {
      expect(screen.getByRole("alert")).toHaveTextContent(
        /Não foi possível carregar as consultas/i,
      );
    });

    expect(consoleSpy).toHaveBeenCalled();

    fireEvent.click(screen.getByRole("button", { name: /Tentar novamente/i }));

    await waitFor(() => {
      expect(
        screen.getByText(/Nenhum paciente nesta lista/i),
      ).toBeInTheDocument();
    });

    expect(fetchSpy).toHaveBeenCalled();
  });
});