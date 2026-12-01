import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { MemoryRouter, Route, Routes } from "react-router";
import { describe, expect, it, vi } from "vitest";
import Saidas, { meta } from "./saidas";

/** Data/hora ISO de hoje no horário local, para o teste não depender do fuso. */
function iso(horas: number, minutos: number): string {
  return new Date(2026, 10, 30, horas, minutos).toISOString();
}

const profissionaisApi = [
  { id: 1, nome: "Dr. Ricardo Mendes", cargo: "Clínico Geral" },
  { id: 2, nome: "Dra. Luiza Freitas", cargo: "Dentista" },
];

const pendentesIniciais = [
  {
    id: 10,
    status: "PENDENTE",
    horarioSolicitacao: iso(15, 10),
    atendimentoId: 100,
    paciente: { nome: "Ana Souza Matias", cpf: "98765432111" },
    profissional: { id: 1, nome: "Dr. Ricardo Mendes" },
  },
  {
    id: 11,
    status: "PENDENTE",
    horarioSolicitacao: iso(15, 30),
    atendimentoId: 101,
    paciente: { nome: "Roberto Oliveira", cpf: "44422211199" },
    profissional: { id: 1, nome: "Dr. Ricardo Mendes" },
  },
  {
    id: 12,
    status: "PENDENTE",
    horarioSolicitacao: iso(16, 0),
    atendimentoId: 102,
    paciente: { nome: "Carla Mendes", cpf: "12345678900" },
    profissional: { id: 2, nome: "Dra. Luiza Freitas" },
  },
];

function resposta(ok: boolean, status: number, dados: unknown): Response {
  return { ok, status, json: async () => dados } as Response;
}

interface OpcoesFetch {
  /** A lista de pedidos falha com esse status nas primeiras `vezes` chamadas. */
  listaFalha?: { status: number; vezes: number };
  /** O PATCH de aceitar responde com esse status de erro. */
  statusAceitar?: number;
}

function criarFetchMock(opcoes: OpcoesFetch = {}) {
  let pendentes = pendentesIniciais.map((item) => ({ ...item }));
  let falhasRestantes = opcoes.listaFalha?.vezes ?? 0;

  return vi.spyOn(globalThis, "fetch").mockImplementation(async (url, init) => {
    const urlStr = String(url);
    const method = init?.method ?? "GET";

    if (method === "PATCH") {
      const id = Number(/\/solicitacoes-saida\/(\d+)\/aceitar/.exec(urlStr)?.[1]);
      if (opcoes.statusAceitar) {
        // Erros de cliente (400/404) significam que o pedido já saiu da lista.
        if (opcoes.statusAceitar < 500) {
          pendentes = pendentes.filter((item) => item.id !== id);
        }
        return resposta(false, opcoes.statusAceitar, {});
      }
      pendentes = pendentes.filter((item) => item.id !== id);
      return resposta(true, 200, { id, status: "ACEITA" });
    }

    if (urlStr.includes("/fila/profissionais")) {
      return resposta(true, 200, profissionaisApi);
    }

    if (urlStr.includes("/solicitacoes-saida")) {
      if (opcoes.listaFalha && falhasRestantes > 0) {
        falhasRestantes -= 1;
        return resposta(false, opcoes.listaFalha.status, {});
      }
      return resposta(true, 200, pendentes);
    }

    return resposta(false, 404, {});
  });
}

function renderizar() {
  return render(
    <MemoryRouter initialEntries={["/saidas"]}>
      <Routes>
        <Route path="/" element={<div>Tela de Login</div>} />
        <Route path="/saidas" element={<Saidas />} />
      </Routes>
    </MemoryRouter>,
  );
}

describe("pages/saidas", () => {
  it("retorna meta, carrega os pedidos do backend e permite aceitar um", async () => {
    expect(meta({} as never)[0]).toEqual({
      title: "Saúde Digital - Solicitações de saída",
    });
    const fetchMock = criarFetchMock();

    renderizar();

    expect(
      screen.getByText("Carregando solicitações de saída..."),
    ).toBeInTheDocument();
    expect(await screen.findByText("Ana Souza Matias")).toBeInTheDocument();
    expect(screen.getByText("CPF: 987.654.321-11")).toBeInTheDocument();
    expect(screen.getByText("15:10")).toBeInTheDocument();
    expect(screen.queryByText("Carla Mendes")).not.toBeInTheDocument();

    fireEvent.click(
      screen.getByRole("button", {
        name: /Aceitar solicitação de saída de Ana Souza Matias/,
      }),
    );

    await waitFor(() =>
      expect(screen.queryByText("Ana Souza Matias")).not.toBeInTheDocument(),
    );
    expect(screen.getByText("Roberto Oliveira")).toBeInTheDocument();
    expect(screen.getByRole("status")).toHaveTextContent(
      "Pedido de saída aceito.",
    );
    expect(fetchMock).toHaveBeenCalledWith(
      expect.stringContaining("/solicitacoes-saida/10/aceitar"),
      expect.objectContaining({ method: "PATCH" }),
    );
  });

  it("mostra os pedidos de cada profissional ao trocar de aba", async () => {
    criarFetchMock();
    renderizar();

    expect(await screen.findByText("Ana Souza Matias")).toBeInTheDocument();

    fireEvent.click(screen.getByRole("tab", { name: /Dra. Luiza Freitas/ }));

    expect(screen.getByText("Carla Mendes")).toBeInTheDocument();
    expect(screen.queryByText("Ana Souza Matias")).not.toBeInTheDocument();
  });

  it("mostra erro ao carregar e permite tentar novamente", async () => {
    vi.spyOn(console, "error").mockImplementation(() => {});
    criarFetchMock({ listaFalha: { status: 500, vezes: 1 } });

    renderizar();

    expect(await screen.findByRole("alert")).toHaveTextContent(
      "Não foi possível carregar as solicitações de saída.",
    );

    fireEvent.click(screen.getByRole("button", { name: "Tentar novamente" }));

    expect(await screen.findByText("Ana Souza Matias")).toBeInTheDocument();
    expect(screen.queryByRole("alert")).not.toBeInTheDocument();
  });

  it("volta para o login e limpa o token quando a sessão expirou (401)", async () => {
    criarFetchMock({ listaFalha: { status: 401, vezes: 99 } });

    renderizar();

    expect(await screen.findByText("Tela de Login")).toBeInTheDocument();
    expect(localStorage.getItem("token")).toBeNull();
  });

  it("avisa e mantém o pedido na lista quando aceitar falha", async () => {
    vi.spyOn(console, "error").mockImplementation(() => {});
    criarFetchMock({ statusAceitar: 500 });
    renderizar();

    expect(await screen.findByText("Ana Souza Matias")).toBeInTheDocument();
    fireEvent.click(
      screen.getByRole("button", {
        name: /Aceitar solicitação de saída de Ana Souza Matias/,
      }),
    );

    expect(await screen.findByRole("alert")).toHaveTextContent(
      "Não foi possível aceitar a solicitação. Tente novamente.",
    );
    expect(screen.getByText("Ana Souza Matias")).toBeInTheDocument();
    expect(screen.queryByRole("status")).not.toBeInTheDocument();
  });

  it("avisa que o pedido não está mais disponível quando já foi aceito (400)", async () => {
    criarFetchMock({ statusAceitar: 400 });
    renderizar();

    expect(await screen.findByText("Ana Souza Matias")).toBeInTheDocument();
    fireEvent.click(
      screen.getByRole("button", {
        name: /Aceitar solicitação de saída de Ana Souza Matias/,
      }),
    );

    expect(await screen.findByRole("alert")).toHaveTextContent(
      "Esta solicitação não está mais disponível.",
    );
    await waitFor(() =>
      expect(screen.queryByText("Ana Souza Matias")).not.toBeInTheDocument(),
    );
  });
});
