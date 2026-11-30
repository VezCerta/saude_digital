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
    localStorage.clear();
    sessionStorage.clear();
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

    expect(filtrarFilas(filas, "clínico geral").length).toBeGreaterThanOrEqual(
      1,
    );
    expect(filtrarFilas(filas, "carlos").length).toBeGreaterThanOrEqual(1);
    expect(filtrarFilas(filas, "beatriz").length).toBeGreaterThanOrEqual(1);
    expect(filtrarFilas(filas, "   ")).toEqual(filas);
    expect(filtrarFilas(filas, "inexistente999")).toHaveLength(0);

    const semChamada = filas.map((f) => ({ ...f, emChamada: null }));
    expect(filtrarFilas(semChamada, "inexistente999")).toHaveLength(0);
  });

  it("obterProfissionais envia Authorization apenas com token e trata falhas", async () => {
    const mockProfissionais = [
      { id: 1, nome: "Dr. Ricardo", cargo: "Clínico Geral" },
      { id: 2, nome: "Dra. Luiza", cargo: "" },
    ];

    const fetchSpy = vi.spyOn(globalThis, "fetch").mockResolvedValueOnce({
      ok: true,
      json: async () => mockProfissionais,
    } as Response);

    const semToken = await obterProfissionais();
    expect(semToken).toHaveLength(2);
    expect(semToken[1].especialidade).toBe("Geral");
    expect(
      (fetchSpy.mock.calls[0][1]?.headers as Record<string, string>)
        .Authorization,
    ).toBeUndefined();

    localStorage.clear();
    sessionStorage.setItem("token", "jwt-sessao");
    fetchSpy.mockResolvedValueOnce({
      ok: true,
      json: async () => mockProfissionais,
    } as Response);

    await obterProfissionais();
    expect(
      (fetchSpy.mock.calls[1][1]?.headers as Record<string, string>)
        .Authorization,
    ).toBe("Bearer jwt-sessao");

    sessionStorage.clear();
    localStorage.setItem("token", "jwt-teste");
    fetchSpy.mockResolvedValueOnce({
      ok: true,
      json: async () => mockProfissionais,
    } as Response);

    await obterProfissionais();
    expect(
      (fetchSpy.mock.calls[2][1]?.headers as Record<string, string>)
        .Authorization,
    ).toBe("Bearer jwt-teste");

    fetchSpy.mockResolvedValueOnce({ ok: false } as Response);
    await expect(obterProfissionais()).rejects.toThrow(
      "Erro ao consultar profissionais",
    );
  });

  it("obterFilas filtra apenas AGUARDANDO na fila, distingue CHAMANDO e trata data inválida", async () => {
    const mockProfissionais = [
      { id: 1, nome: "Dr. Ricardo", cargo: "Clínico Geral" },
      { id: 2, nome: "Dra. Luiza", cargo: "" },
      { id: 3, nome: "Dr. Pedro", cargo: "Cardio" },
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
        posicao: 3,
        dataHoraChegada: "2026-11-30T10:05:00Z",
        profissional: { id: 1, nome: "Dr. Ricardo", cargo: "Clínico Geral" },
        paciente: { id: 101, nome: "Paciente Fila" },
      },
      {
        id: 12,
        senha: "A003",
        status: "AGUARDANDO",
        dataHoraChegada: "data-invalida",
        profissional: { id: 1, nome: "Dr. Ricardo", cargo: "Clínico Geral" },
      },
      {
        id: 13,
        senha: "A004",
        status: "FINALIZADO",
        profissional: { id: 1, nome: "Dr. Ricardo", cargo: "Clínico Geral" },
        paciente: { id: 103, nome: "Paciente Finalizado" },
      },
      {
        id: 14,
        senha: "A005",
        status: "AUSENTE",
        profissional: { id: 1, nome: "Dr. Ricardo", cargo: "Clínico Geral" },
        paciente: { id: 104, nome: "Paciente Ausente" },
      },
      {
        id: 15,
        senha: "A006",
        status: "CHAMANDO",
        profissional: { id: 3, nome: "Dr. Pedro", cargo: "Cardio" },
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
    expect(filas).toHaveLength(3);
    expect(filas[0].emChamada?.paciente.nome).toBe("Paciente Chamado");
    expect(filas[0].emChamada?.emAtendimento).toBe(true);
    expect(filas[0].pacientes).toHaveLength(2);
    expect(filas[0].pacientes[0].posicao).toBe(3);
    expect(filas[0].pacientes[1].nome).toBe("Paciente");
    expect(filas[0].pacientes[1].chegada).toBe("08:00");
    expect(filas[1].profissional.especialidade).toBe("Geral");
    expect(filas[1].emChamada).toBeNull();
    expect(filas[2].emChamada?.paciente.nome).toBe("Paciente");
    expect(filas[2].emChamada?.emAtendimento).toBe(false);
  });

  it("obterFilas trata lista vazia, erro HTTP e erro de rede", async () => {
    vi.spyOn(globalThis, "fetch")
      .mockResolvedValueOnce({ ok: true, json: async () => [] } as Response)
      .mockResolvedValueOnce({ ok: true, json: async () => [] } as Response);

    expect(await obterFilas()).toEqual([]);

    vi.spyOn(globalThis, "fetch")
      .mockResolvedValueOnce({ ok: false } as Response)
      .mockResolvedValueOnce({ ok: true, json: async () => [] } as Response);

    await expect(obterFilas()).rejects.toThrow(
      "Erro ao consultar dados da fila",
    );

    vi.spyOn(globalThis, "fetch")
      .mockResolvedValueOnce({ ok: true, json: async () => [] } as Response)
      .mockResolvedValueOnce({ ok: false } as Response);

    await expect(obterFilas()).rejects.toThrow(
      "Erro ao consultar dados da fila",
    );

    vi.spyOn(globalThis, "fetch").mockRejectedValueOnce(
      new Error("Falha de rede"),
    );

    await expect(obterFilas()).rejects.toThrow("Falha de rede");
  });

  it("atualizarStatusPaciente valida ID estritamente, envia PATCH e trata erros", async () => {
    const fetchSpy = vi.spyOn(globalThis, "fetch").mockResolvedValueOnce({
      ok: true,
    } as Response);

    await atualizarStatusPaciente("15", "EM_ATENDIMENTO");
    expect(fetchSpy).toHaveBeenCalled();

    fetchSpy.mockResolvedValueOnce({ ok: false } as Response);
    await expect(atualizarStatusPaciente(15, "FINALIZADO")).rejects.toThrow(
      "Erro ao atualizar status",
    );

    await expect(atualizarStatusPaciente("p-101", "STATUS")).rejects.toThrow(
      "ID de atendimento inválido",
    );
    await expect(atualizarStatusPaciente(0, "STATUS")).rejects.toThrow(
      "ID de atendimento inválido",
    );
  });

  it("removerPacienteDaFila valida ID estritamente, envia PATCH e trata erros", async () => {
    const fetchSpy = vi.spyOn(globalThis, "fetch").mockResolvedValueOnce({
      ok: true,
    } as Response);

    await removerPacienteDaFila(20);
    expect(fetchSpy).toHaveBeenCalled();

    fetchSpy.mockResolvedValueOnce({ ok: false } as Response);
    await expect(removerPacienteDaFila("20")).rejects.toThrow(
      "Erro ao remover da fila",
    );

    await expect(removerPacienteDaFila("p-20")).rejects.toThrow(
      "ID de atendimento inválido",
    );
    await expect(removerPacienteDaFila(0)).rejects.toThrow(
      "ID de atendimento inválido",
    );
  });
});