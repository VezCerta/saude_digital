import { describe, expect, it, vi } from "vitest";
import { ApiError } from "./api";
import {
  aceitarSolicitacao,
  listarSolicitacoes,
  solicitacoesDoProfissional,
} from "./solicitacoes";

/** Data/hora ISO de hoje no horário local, para o teste não depender do fuso. */
function iso(horas: number, minutos: number): string {
  return new Date(2026, 10, 30, horas, minutos).toISOString();
}

function respostaOk(dados: unknown): Response {
  return { ok: true, status: 200, json: async () => dados } as Response;
}

function respostaErro(status: number): Response {
  return { ok: false, status, json: async () => ({}) } as Response;
}

describe("services/solicitacoes", () => {
  it("filtra solicitações por profissional e ordena por horário crescente", () => {
    const lista = [
      {
        id: "1",
        nome: "Carlos",
        cpf: "111.111.111-11",
        horario: "16:00",
        profissionalId: "p1",
      },
      {
        id: "2",
        nome: "Ana",
        cpf: "222.222.222-22",
        horario: "09:30",
        profissionalId: "p1",
      },
      {
        id: "3",
        nome: "Bruno",
        cpf: "333.333.333-33",
        horario: "08:00",
        profissionalId: "p2",
      },
    ];

    expect(solicitacoesDoProfissional(lista, "p1").map((s) => s.id)).toEqual([
      "2",
      "1",
    ]);
  });

  describe("listarSolicitacoes", () => {
    it("busca os pedidos pendentes com o token e converte para o formato da tela", async () => {
      const fetchMock = vi.spyOn(globalThis, "fetch").mockResolvedValue(
        respostaOk([
          {
            id: 10,
            status: "PENDENTE",
            horarioSolicitacao: iso(15, 10),
            atendimentoId: 100,
            paciente: { nome: "Ana Souza Matias", cpf: "98765432111" },
            profissional: { id: 1, nome: "Dr. Ricardo Mendes" },
          },
        ]),
      );

      const resultado = await listarSolicitacoes();

      expect(resultado).toEqual([
        {
          id: "10",
          nome: "Ana Souza Matias",
          cpf: "987.654.321-11",
          horario: "15:10",
          profissionalId: "1",
        },
      ]);
      expect(fetchMock).toHaveBeenCalledWith(
        expect.stringContaining("/solicitacoes-saida"),
        expect.objectContaining({
          method: "GET",
          headers: expect.objectContaining({
            Authorization: "Bearer token-teste",
          }),
        }),
      );
    });

    it("tolera dados faltando: sem paciente, sem profissional e horário inválido", async () => {
      vi.spyOn(globalThis, "fetch").mockResolvedValue(
        respostaOk([
          {
            id: 11,
            status: "PENDENTE",
            horarioSolicitacao: "isso-nao-e-data",
            atendimentoId: 101,
            profissional: null,
          },
          { id: 12, status: "PENDENTE", atendimentoId: 102 },
        ]),
      );

      expect(await listarSolicitacoes()).toEqual([
        { id: "11", nome: "", cpf: "", horario: "--:--", profissionalId: "" },
        { id: "12", nome: "", cpf: "", horario: "--:--", profissionalId: "" },
      ]);
    });

    it("devolve lista vazia quando a resposta não é uma lista", async () => {
      vi.spyOn(globalThis, "fetch").mockResolvedValue(respostaOk({}));

      expect(await listarSolicitacoes()).toEqual([]);
    });

    it("lança ApiError com o status quando o backend responde erro", async () => {
      vi.spyOn(globalThis, "fetch").mockResolvedValue(respostaErro(401));

      const promessa = listarSolicitacoes();

      await expect(promessa).rejects.toBeInstanceOf(ApiError);
      await expect(promessa).rejects.toMatchObject({ status: 401 });
    });
  });

  describe("aceitarSolicitacao", () => {
    it("chama PATCH /solicitacoes-saida/:id/aceitar com o token", async () => {
      const fetchMock = vi
        .spyOn(globalThis, "fetch")
        .mockResolvedValue(respostaOk({ id: 10, status: "ACEITA" }));

      await aceitarSolicitacao("10");

      expect(fetchMock).toHaveBeenCalledWith(
        expect.stringContaining("/solicitacoes-saida/10/aceitar"),
        expect.objectContaining({
          method: "PATCH",
          headers: expect.objectContaining({
            Authorization: "Bearer token-teste",
          }),
        }),
      );
    });

    it("rejeita id inválido sem chamar o backend", async () => {
      const fetchMock = vi.spyOn(globalThis, "fetch");

      await expect(aceitarSolicitacao("abc")).rejects.toThrow(
        "ID de atendimento inválido",
      );
      expect(fetchMock).not.toHaveBeenCalled();
    });

    it("lança ApiError com o status quando o backend responde erro", async () => {
      vi.spyOn(globalThis, "fetch").mockResolvedValue(respostaErro(400));

      await expect(aceitarSolicitacao("10")).rejects.toMatchObject({
        status: 400,
      });
    });
  });
});
