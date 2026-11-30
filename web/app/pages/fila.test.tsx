import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import {
  cleanup,
  fireEvent,
  render,
  screen,
  waitFor,
  within,
} from "@testing-library/react";
import { MemoryRouter } from "react-router";
import Fila, { meta } from "./fila";

const mockProfissionais = [
  { id: 1, nome: "Dr. Ricardo Mendes", cargo: "Clínico geral" },
  { id: 2, nome: "Dra. Luiza Freitas", cargo: "Pediatria" },
];

const mockAtendimentos = [
  {
    id: 100,
    senha: "A001",
    status: "EM_ATENDIMENTO",
    dataHoraChegada: "2026-11-30T08:05:00Z",
    profissional: { id: 1, nome: "Dr. Ricardo Mendes", cargo: "Clínico geral" },
    paciente: { id: 10, nome: "Beatriz Souza Oliveira" },
  },
  {
    id: 101,
    senha: "A002",
    status: "AGUARDANDO",
    dataHoraChegada: "2026-11-30T08:12:00Z",
    profissional: { id: 1, nome: "Dr. Ricardo Mendes", cargo: "Clínico geral" },
    paciente: { id: 11, nome: "Carlos Roberto Pereira" },
  },
  {
    id: 102,
    senha: "A003",
    status: "AGUARDANDO",
    dataHoraChegada: "2026-11-30T08:20:00Z",
    profissional: { id: 1, nome: "Dr. Ricardo Mendes", cargo: "Clínico geral" },
    paciente: { id: 12, nome: "Ana Souza Matias" },
  },
];

function criarFetchMock(
  profissionais = mockProfissionais,
  atendimentosIniciais = mockAtendimentos,
  falharPatch = false,
) {
  let atendimentos = atendimentosIniciais.map((item) => ({ ...item }));

  return vi.spyOn(globalThis, "fetch").mockImplementation(async (url, init) => {
    const urlStr = String(url);
    const method = init?.method ?? "GET";

    if (method === "PATCH") {
      if (falharPatch) {
        return { ok: false, json: async () => ({}) } as Response;
      }
      if (urlStr.includes("/status") && init?.body) {
        const body = JSON.parse(String(init.body)) as { status: string };
        const idMatch = /\/fila\/(\d+)\/status/.exec(urlStr);
        const idNum = idMatch ? Number.parseInt(idMatch[1], 10) : -1;
        atendimentos = atendimentos.map((item) =>
          item.id === idNum ? { ...item, status: body.status } : item,
        );
      } else if (urlStr.includes("/remover")) {
        const idMatch = /\/fila\/(\d+)\/remover/.exec(urlStr);
        const idNum = idMatch ? Number.parseInt(idMatch[1], 10) : -1;
        atendimentos = atendimentos.filter((item) => item.id !== idNum);
      }
      return {
        ok: true,
        json: async () => ({ sucesso: true }),
      } as Response;
    }

    if (urlStr.includes("/fila/profissionais")) {
      return {
        ok: true,
        json: async () => profissionais,
      } as Response;
    }

    return {
      ok: true,
      json: async () => atendimentos,
    } as Response;
  });
}

function obterBotoesDaLinha(nomePaciente: string): HTMLElement[] {
  let atual: HTMLElement | null = screen.getByText(nomePaciente);
  while (atual) {
    const botoes = within(atual).queryAllByRole("button");
    if (botoes.length > 0) return botoes;
    atual = atual.parentElement;
  }
  return [];
}

describe("pages/fila", () => {
  beforeEach(() => {
    vi.restoreAllMocks();
  });

  afterEach(() => {
    cleanup();
    vi.restoreAllMocks();
  });

  it("carrega filas da API, filtra por busca, troca de profissional e navega", async () => {
    criarFetchMock();

    render(
      <MemoryRouter>
        <Fila />
      </MemoryRouter>,
    );

    expect(
      screen.getByText(/Carregando filas de atendimento/i),
    ).toBeInTheDocument();

    await waitFor(() => {
      expect(screen.getByText("Beatriz Souza Oliveira")).toBeInTheDocument();
    });

    const campoBusca = screen.getByLabelText(
      /Buscar fila por médico ou paciente/i,
    );
    fireEvent.change(campoBusca, { target: { value: "Carlos" } });
    expect(screen.getByText("Carlos Roberto Pereira")).toBeInTheDocument();

    fireEvent.change(campoBusca, { target: { value: "inexistente999" } });
    expect(
      screen.getByText(/Nenhum resultado para a busca/i),
    ).toBeInTheDocument();

    fireEvent.change(campoBusca, { target: { value: "" } });

    fireEvent.click(screen.getByText("Dra. Luiza Freitas"));
    expect(
      screen.getByText(/Fila de Dra\. Luiza Freitas/i),
    ).toBeInTheDocument();

    fireEvent.click(screen.getByRole("button", { name: /\+ Nova consulta/i }));
  });

  it("finaliza atendimento, chama próximo e alterna pausa da fila", async () => {
    criarFetchMock();

    render(
      <MemoryRouter>
        <Fila />
      </MemoryRouter>,
    );

    await waitFor(() => {
      expect(screen.getByText("Beatriz Souza Oliveira")).toBeInTheDocument();
    });

    fireEvent.click(screen.getByRole("button", { name: /Chamar novamente/i }));
    fireEvent.click(
      screen.getByRole("button", { name: /Finalizar atendimento/i }),
    );

    await waitFor(() => {
      expect(
        screen.getByText(/Nenhum paciente em chamada no momento/i),
      ).toBeInTheDocument();
    });

    fireEvent.click(screen.getByRole("button", { name: /Chamar próximo/i }));

    await waitFor(() => {
      expect(
        screen.getByText(/Chamando Carlos Roberto Pereira/i),
      ).toBeInTheDocument();
    });

    fireEvent.click(screen.getByRole("button", { name: /Pausar fila/i }));
    expect(screen.getByText("Pausada")).toBeInTheDocument();

    fireEvent.click(screen.getByRole("button", { name: /Retomar fila/i }));
    expect(screen.queryByText("Pausada")).not.toBeInTheDocument();
  });

  it("permite iniciar atendimento e registrar ausência para paciente em status CHAMANDO", async () => {
    const atendimentosChamando = [
      { ...mockAtendimentos[0], status: "CHAMANDO" },
      mockAtendimentos[1],
    ];
    criarFetchMock(mockProfissionais, atendimentosChamando);

    render(
      <MemoryRouter>
        <Fila />
      </MemoryRouter>,
    );

    await waitFor(() => {
      expect(screen.getByText(/Chamando agora/i)).toBeInTheDocument();
    });

    fireEvent.click(
      screen.getByRole("button", { name: /Iniciar atendimento/i }),
    );

    await waitFor(() => {
      expect(
        screen.getByText(/Atendimento de Beatriz Souza Oliveira iniciado/i),
      ).toBeInTheDocument();
    });

    cleanup();
    criarFetchMock(mockProfissionais, atendimentosChamando);

    render(
      <MemoryRouter>
        <Fila />
      </MemoryRouter>,
    );

    await waitFor(() => {
      expect(
        screen.getByRole("button", { name: /Registrar ausência/i }),
      ).toBeInTheDocument();
    });

    fireEvent.click(
      screen.getByRole("button", { name: /Registrar ausência/i }),
    );

    await waitFor(() => {
      expect(
        screen.getByText(/Ausência de Beatriz Souza Oliveira registrada/i),
      ).toBeInTheDocument();
    });
  });

  it("exibe mensagem de erro e mantém paciente na tela quando a API falha", async () => {
    const consoleSpy = vi.spyOn(console, "error").mockImplementation(() => {});
    criarFetchMock(mockProfissionais, mockAtendimentos, true);

    render(
      <MemoryRouter>
        <Fila />
      </MemoryRouter>,
    );

    await waitFor(() => {
      expect(screen.getByText("Beatriz Souza Oliveira")).toBeInTheDocument();
    });

    fireEvent.click(
      screen.getByRole("button", { name: /Finalizar atendimento/i }),
    );

    await waitFor(() => {
      expect(
        screen.getByText(/Erro ao finalizar atendimento/i),
      ).toBeInTheDocument();
    });

    expect(screen.getByText("Beatriz Souza Oliveira")).toBeInTheDocument();
    expect(consoleSpy).toHaveBeenCalled();
  });

  it("executa todas as ações da tabela incluindo subir posição e remover paciente", async () => {
    criarFetchMock();
    render(
      <MemoryRouter>
        <Fila />
      </MemoryRouter>,
    );

    await waitFor(() => {
      expect(screen.getByText("Ana Souza Matias")).toBeInTheDocument();
    });

    const totalBotoes = obterBotoesDaLinha("Ana Souza Matias").length;
    cleanup();

    for (let i = 0; i < totalBotoes; i += 1) {
      criarFetchMock();
      render(
        <MemoryRouter>
          <Fila />
        </MemoryRouter>,
      );

      await waitFor(() => {
        expect(screen.getByText("Ana Souza Matias")).toBeInTheDocument();
      });

      const botoes = obterBotoesDaLinha("Ana Souza Matias");
      fireEvent.click(botoes[i]);

      const botaoConfirmar = screen.queryByRole("button", {
        name: /Remover paciente/i,
      });
      if (botaoConfirmar) {
        fireEvent.click(screen.getByRole("button", { name: /Cancelar/i }));
        fireEvent.click(obterBotoesDaLinha("Ana Souza Matias")[i]);
        fireEvent.click(
          screen.getByRole("button", { name: /Remover paciente/i }),
        );
        await waitFor(() => {
          expect(screen.getByText(/removido da fila/i)).toBeInTheDocument();
        });
      }

      cleanup();
    }
  });

  it("exibe estado vazio quando não há filas e trata erro de carregamento", async () => {
    criarFetchMock([], []);
    render(
      <MemoryRouter>
        <Fila />
      </MemoryRouter>,
    );

    await waitFor(() => {
      expect(
        screen.getByText(/Nenhuma fila cadastrada no sistema/i),
      ).toBeInTheDocument();
    });

    cleanup();

    const consoleSpy = vi.spyOn(console, "error").mockImplementation(() => {});
    vi.spyOn(globalThis, "fetch").mockRejectedValueOnce(
      new Error("Falha de rede"),
    );

    render(
      <MemoryRouter>
        <Fila />
      </MemoryRouter>,
    );

    await waitFor(() => {
      expect(consoleSpy).toHaveBeenCalled();
    });
  });

  it("retorna metadados da página", () => {
    const metaTags = meta({} as Parameters<typeof meta>[0]);
    expect(metaTags).toEqual([
      { title: "Saúde Digital - Fila" },
      {
        name: "description",
        content: "Acompanhe as filas de atendimento da UBS",
      },
    ]);
  });
});