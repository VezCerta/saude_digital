import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import {
  atualizarStatusPaciente,
  filtrarFilas,
  normalizarTexto,
  numerarPosicoes,
  obterFilas,
  obterFilasMock,
  obterProfissionais,
  removerPacienteDaFila,
} from "./fila";

describe("services/fila", () => {
  beforeEach(() => {
    vi.restoreAllMocks();
  });

  afterEach(() => {
    vi.restoreAllMocks();
  });

  it("numera posições a partir de 1 mantendo valores padrão", () => {
    const lista = numerarPosicoes([
      { id: "1", nome: "Carlos" },
      { id: "2", nome: "Ana", chegada: "09:00", prioridade: "Preferencial" },
    ]);

    expect(lista[0].posicao).toBe(1);
    expect(lista[0].chegada).toBe("08:00");
    expect(lista[0].prioridade).toBe("Normal");
    expect(lista[1].posicao).toBe(2);
    expect(lista[1].chegada).toBe("09:00");
    expect(lista[1].prioridade).toBe("Preferencial");
  });

  it("normaliza texto removendo acentos e convertendo para minúsculas", () => {
    expect(normalizarTexto("Clínico Geral")).toBe("clinico geral");
    expect(normalizarTexto("ATENÇÃO")).toBe("atencao");
  });

  it("retorna cópias independentes em obterFilasMock", () => {
    const a = obterFilasMock();
    const b = obterFilasMock();
    expect(a).not.toBe(b);
    expect(a.length).toBeGreaterThan(0);
    expect(a[0].pacientes[0].posicao).toBe(1);
  });

  it("filtra filas por profissional, especialidade, paciente e chamada ativa", () => {
    const filas = obterFilasMock();

    const porProfissional = filtrarFilas(filas, "clínico geral");
    expect(porProfissional.length).toBeGreaterThanOrEqual(1);

    const porPaciente = filtrarFilas(filas, "carlos");
    expect(porPaciente.length).toBeGreaterThanOrEqual(1);

    const buscaVazia = filtrarFilas(filas, "   ");
    expect(buscaVazia).toEqual(filas);

    const semResultado = filtrarFilas(filas, "inexistente999");
    expect(semResultado).toHaveLength(0);
  });

  it("obterProfissionais busca dados da API com sucesso", async () => {
    const mockProfissionais = [
      { id: 1, nome: "Dr. Ricardo", cargo: "Clínico Geral" },
      { id: 2, nome: "Dra. Luiza", cargo: "" },
    ];

    vi.spyOn(globalThis, "fetch").mockResolvedValueOnce({
      ok: true,
      json: async () => mockProfissionais,
    } as Response);

    const resultado = await obterProfissionais();
    expect(resultado).toHaveLength(2);
    expect(resultado[0].nome).toBe("Dr. Ricardo");
    expect(resultado[1].especialidade).toBe("Geral");
  });

  it("obterProfissionais lança erro quando a requisição falha", async () => {
    vi.spyOn(globalThis, "fetch").mockResolvedValueOnce({
      ok: false,
    } as Response);

    await expect(obterProfissionais()).rejects.toThrow(
      "Erro ao consultar profissionais",
    );
  });

  it("obterFilas monta a estrutura de atendimento e chamada corretamente", async () => {
    const mockProfissionais = [
      { id: 1, nome: "Dr. Ricardo", cargo: "Clínico Geral" },
    ];
    const mockAtendimentos = [
      {
        id: 10,
        senha: "A001",
        status: "EM_ATENDIMENTO",
        dataHoraChegada: "2026-11-30T10:00:00Z",
        profissional: { id: 1, nome: "Dr. Ricardo", cargo: "Clínico Geral" },
        paciente: { id: 100, nome: "Paciente Chamado" },
      },
      {
        id: 11,
        senha: "A002",
        status: "AGUARDANDO",
        dataHoraChegada: "2026-11-30T10:05:00Z",
        profissional: { id: 1, nome: "Dr. Ricardo", cargo: "Clínico Geral" },
        paciente: { id: 101, nome: "Paciente Fila" },
      },
      {
        id: 12,
        senha: "A003",
        status: "AGUARDANDO",
        profissional: { id: 1, nome: "Dr. Ricardo", cargo: "Clínico Geral" },
        paciente: { id: 102, nome: "Paciente Sem Hora" },
      },
    ];

    vi.spyOn(globalThis, "fetch")
      .mockResolvedValueOnce({
        ok: true,
        json: async () => mockProfissionais,
      } as Response)
      .mockResolvedValueOnce({
        ok: true,
        json: async () => mockAtendimentos,
      } as Response);

    const filas = await obterFilas();
    expect(filas).toHaveLength(1);
    expect(filas[0].emChamada?.paciente.nome).toBe("Paciente Chamado");
    expect(filas[0].pacientes).toHaveLength(2);
    expect(filas[0].pacientes[0].nome).toBe("Paciente Fila");
  });

  it("obterFilas retorna array vazio quando não há profissionais", async () => {
    vi.spyOn(globalThis, "fetch")
      .mockResolvedValueOnce({
        ok: true,
        json: async () => [],
      } as Response)
      .mockResolvedValueOnce({
        ok: true,
        json: async () => [],
      } as Response);

    const filas = await obterFilas();
    expect(filas).toEqual([]);
  });

  it("obterFilas lança erro quando uma das requisições falha", async () => {
    vi.spyOn(globalThis, "fetch")
      .mockResolvedValueOnce({ ok: false } as Response)
      .mockResolvedValueOnce({ ok: true, json: async () => [] } as Response);

    await expect(obterFilas()).rejects.toThrow(
      "Erro ao consultar dados da fila",
    );
  });

  it("atualizarStatusPaciente envia PATCH com status e trata erros", async () => {
    const fetchSpy = vi.spyOn(globalThis, "fetch").mockResolvedValueOnce({
      ok: true,
    } as Response);

    await atualizarStatusPaciente("15", "EM_ATENDIMENTO");
    expect(fetchSpy).toHaveBeenCalled();

    fetchSpy.mockResolvedValueOnce({ ok: false } as Response);
    await expect(atualizarStatusPaciente(15, "FINALIZADO")).rejects.toThrow(
      "Erro ao atualizar status",
    );

    await expect(
      atualizarStatusPaciente("invalido", "STATUS"),
    ).resolves.toBeUndefined();
  });

  it("removerPacienteDaFila envia PATCH para remoção e trata erros", async () => {
    const fetchSpy = vi.spyOn(globalThis, "fetch").mockResolvedValueOnce({
      ok: true,
    } as Response);

    await removerPacienteDaFila(20);
    expect(fetchSpy).toHaveBeenCalled();

    fetchSpy.mockResolvedValueOnce({ ok: false } as Response);
    await expect(removerPacienteDaFila("20")).rejects.toThrow(
      "Erro ao remover da fila",
    );

    await expect(removerPacienteDaFila("abc")).resolves.toBeUndefined();
  });
});