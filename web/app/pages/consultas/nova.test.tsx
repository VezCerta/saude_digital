import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import {
  cleanup,
  fireEvent,
  render,
  screen,
  waitFor,
} from "@testing-library/react";
import { MemoryRouter } from "react-router";
import NovaConsulta, { meta } from "./nova";

const mockProfissionais = [
  { id: 1, nome: "Dr. Ricardo Mendes", cargo: "Clínico geral" },
  { id: 2, nome: "Dra. Luiza Freitas", cargo: "Pediatria" },
];

function preencherFormulario() {
  fireEvent.change(screen.getByLabelText("Nome Completo"), {
    target: { value: "Maria da Silva" },
  });
  fireEvent.change(screen.getByLabelText("CPF"), {
    target: { value: "12345678901" },
  });
  fireEvent.change(screen.getByLabelText("Cartão do SUS"), {
    target: { value: "700001234567890" },
  });
  fireEvent.change(screen.getByLabelText("Telefone com DDD"), {
    target: { value: "88999887766" },
  });
  fireEvent.change(screen.getByLabelText("Data de Nascimento"), {
    target: { value: "1990-05-10" },
  });
  fireEvent.change(screen.getByLabelText("CEP"), {
    target: { value: "63800000" },
  });
  fireEvent.change(screen.getByLabelText("Endereço Residencial"), {
    target: { value: "Rua A, 10" },
  });

  fireEvent.click(
    screen.getByRole("button", { name: /Informações da Consulta/ }),
  );
  fireEvent.change(screen.getByLabelText("Tipo de Consulta"), {
    target: { value: "Clínico geral" },
  });
  fireEvent.change(screen.getByLabelText("Médico"), {
    target: { value: "1" },
  });
  fireEvent.change(screen.getByLabelText("Data"), {
    target: { value: "2026-11-30" },
  });
  fireEvent.change(screen.getByLabelText("Horário"), {
    target: { value: "09:30" },
  });
  fireEvent.change(screen.getByLabelText("Prioridade"), {
    target: { value: "Normal" },
  });
}

describe("pages/consultas/nova", () => {
  beforeEach(() => {
    vi.restoreAllMocks();
  });

  afterEach(() => {
    cleanup();
    vi.restoreAllMocks();
  });

  it("retorna metadados e consulta CEP com sucesso, não encontrado e erro", async () => {
    expect(meta({} as never)[0]).toEqual({
      title: "Saúde Digital - Nova consulta",
    });

    let chamadasCep = 0;
    vi.spyOn(globalThis, "fetch").mockImplementation(async (url) => {
      if (String(url).includes("/fila/profissionais")) {
        return { ok: true, json: async () => mockProfissionais } as Response;
      }
      chamadasCep += 1;
      if (chamadasCep === 1) {
        return new Response(
          JSON.stringify({
            logradouro: "Rua Nova",
            bairro: "Centro",
            localidade: "Quixeramobim",
            uf: "CE",
          }),
          { status: 200 },
        );
      }
      if (chamadasCep === 2) {
        return new Response(JSON.stringify({ erro: true }), { status: 200 });
      }
      throw new Error("Erro de rede");
    });

    render(
      <MemoryRouter>
        <NovaConsulta />
      </MemoryRouter>,
    );

    const botaoBuscar = screen.getByRole("button", { name: "Buscar" });
    expect(botaoBuscar).toBeDisabled();

    fireEvent.change(screen.getByLabelText("CEP"), {
      target: { value: "63800000" },
    });
    expect(botaoBuscar).toBeEnabled();
    fireEvent.click(botaoBuscar);

    await waitFor(() => {
      expect(screen.getByLabelText("Endereço Residencial")).toHaveValue(
        "Rua Nova, Centro, Quixeramobim - CE",
      );
    });

    fireEvent.click(botaoBuscar);
    await waitFor(() => {
      expect(screen.getByRole("alert")).toHaveTextContent(
        "CEP não encontrado.",
      );
    });

    fireEvent.click(botaoBuscar);
    await waitFor(() => {
      expect(screen.getByRole("alert")).toHaveTextContent(
        "Não foi possível consultar o CEP. Tente novamente.",
      );
    });
  });

  it("carrega profissionais da API, preenche formulário e cadastra consulta", async () => {
    vi.spyOn(globalThis, "fetch").mockImplementation(async (url, init) => {
      const urlStr = String(url);
      if (urlStr.includes("/fila/profissionais")) {
        return { ok: true, json: async () => mockProfissionais } as Response;
      }
      if (urlStr.includes("/pacientes") && init?.method === "POST") {
        return {
          ok: true,
          json: async () => ({
            id: 50,
            nome: "Maria da Silva",
            identificador: "12345678901",
          }),
        } as Response;
      }
      if (urlStr.includes("/pacientes")) {
        return { ok: true, json: async () => [] } as Response;
      }
      return { ok: true, json: async () => ({ id: 200 }) } as Response;
    });

    render(
      <MemoryRouter>
        <NovaConsulta />
      </MemoryRouter>,
    );

    await waitFor(() => {
      expect(
        screen.getByLabelText("Tipo de Consulta"),
      ).not.toBeDisabled();
    });

    preencherFormulario();

    const botaoCadastrar = screen.getByRole("button", {
      name: /Cadastrar nova consulta/i,
    });
    expect(botaoCadastrar).toBeEnabled();
    fireEvent.click(botaoCadastrar);

    await waitFor(() => {
      expect(screen.getByRole("status")).toBeInTheDocument();
    });
  });

  it("exibe alertas quando falha o carregamento de profissionais ou o cadastro", async () => {
    const consoleSpy = vi.spyOn(console, "error").mockImplementation(() => {});
    vi.spyOn(globalThis, "fetch").mockRejectedValueOnce(
      new Error("API indisponível"),
    );

    render(
      <MemoryRouter>
        <NovaConsulta />
      </MemoryRouter>,
    );

    fireEvent.click(
      screen.getByRole("button", { name: /Informações da Consulta/ }),
    );

    await waitFor(() => {
      expect(screen.getByRole("alert")).toHaveTextContent(
        /Não foi possível carregar os profissionais/i,
      );
    });

    cleanup();

    vi.spyOn(globalThis, "fetch").mockImplementation(async (url) => {
      if (String(url).includes("/fila/profissionais")) {
        return { ok: true, json: async () => mockProfissionais } as Response;
      }
      return { ok: false } as Response;
    });

    render(
      <MemoryRouter>
        <NovaConsulta />
      </MemoryRouter>,
    );

    await waitFor(() => {
      expect(
        screen.getByLabelText("Tipo de Consulta"),
      ).not.toBeDisabled();
    });

    preencherFormulario();
    fireEvent.click(
      screen.getByRole("button", { name: /Cadastrar nova consulta/i }),
    );

    await waitFor(() => {
      expect(screen.getByRole("alert")).toHaveTextContent(
        /Não foi possível cadastrar a consulta/i,
      );
    });

    expect(consoleSpy).toHaveBeenCalled();
  });
});