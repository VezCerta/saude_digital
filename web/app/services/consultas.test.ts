import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import {
  CONSULTA_VAZIA,
  PACIENTE_VAZIO,
  consultaCompleta,
  listarConsultas,
  listarEspecialidades,
  listarProfissionais,
  pacienteCompleto,
  registrarConsulta,
  rotuloStatusConsulta,
} from "./consultas";

const pacienteValido = {
  nome: "Maria Silva",
  cpf: "123.456.789-01",
  cartaoSus: "700 0012 3456 7890",
  telefone: "(88) 99988-7766",
  dataNascimento: "1990-05-10",
  cep: "63800-000",
  endereco: "Rua Central, 10",
};

const consultaValida = {
  especialidade: "Clínico geral",
  profissionalId: "1",
  data: "2026-11-30",
  horario: "09:00",
  prioridade: "Normal",
};

describe("services/consultas", () => {
  beforeEach(() => {
    vi.restoreAllMocks();
    localStorage.clear();
    sessionStorage.clear();
  });

  afterEach(() => {
    vi.restoreAllMocks();
  });

  it("lista especialidades únicas mantendo a ordem e traduz status", () => {
    const especialidades = listarEspecialidades([
      { id: "1", nome: "Dr. A", especialidade: "Clínico geral" },
      { id: "2", nome: "Dra. B", especialidade: "Pediatria" },
      { id: "3", nome: "Dr. C", especialidade: "Clínico geral" },
    ]);

    expect(especialidades).toEqual(["Clínico geral", "Pediatria"]);
    expect(rotuloStatusConsulta("AGUARDANDO")).toBe("Aguardando");
    expect(rotuloStatusConsulta("EM_ATENDIMENTO")).toBe("Em atendimento");
    expect(rotuloStatusConsulta("FINALIZADO")).toBe("Finalizado");
  });

  it("valida preenchimento completo do paciente e da consulta", () => {
    expect(pacienteCompleto(PACIENTE_VAZIO)).toBe(false);
    expect(pacienteCompleto(pacienteValido)).toBe(true);
    expect(pacienteCompleto({ ...pacienteValido, cpf: "123" })).toBe(false);
    expect(
      pacienteCompleto({ ...pacienteValido, telefone: "(88) 3441-1234" }),
    ).toBe(true);

    expect(consultaCompleta(CONSULTA_VAZIA)).toBe(false);
    expect(consultaCompleta(consultaValida)).toBe(true);
  });

  it("listarProfissionais retorna profissionais mock para telas legadas", () => {
    expect(listarProfissionais().length).toBeGreaterThan(0);
  });

  it("listarConsultas mapeia resposta da API, aplica filtros e trata erro", async () => {
    const fetchSpy = vi.spyOn(globalThis, "fetch").mockResolvedValueOnce({
      ok: true,
      json: async () => [
        {
          id: 10,
          status: "AGUARDANDO",
          horario: "2026-11-30T11:30:00Z",
          paciente: { nome: "Maria Silva", cpf: "12345678901" },
          profissional: { id: 1, nome: "Dr. Ricardo" },
        },
        {
          id: 11,
          status: "FINALIZADO",
          profissional: null,
        },
      ],
    } as Response);

    const lista = await listarConsultas();
    expect(lista).toHaveLength(2);
    expect(lista[0].pacienteNome).toBe("Maria Silva");
    expect(lista[0].profissionalId).toBe("1");
    expect(lista[1].pacienteNome).toBe("Paciente");
    expect(lista[1].profissionalId).toBeNull();

    fetchSpy.mockResolvedValueOnce({
      ok: true,
      json: async () => [],
    } as Response);

    await listarConsultas("1", "2026-11-30");
    expect(fetchSpy).toHaveBeenLastCalledWith(
      expect.stringContaining("/consultas?profissionalId=1&data=2026-11-30"),
      expect.anything(),
    );

    fetchSpy.mockResolvedValueOnce({ ok: false } as Response);
    await expect(listarConsultas()).rejects.toThrow(
      "Erro ao consultar agendamentos",
    );
  });

  it("registrarConsulta reaproveita paciente existente por CPF", async () => {
    const fetchSpy = vi
      .spyOn(globalThis, "fetch")
      .mockResolvedValueOnce({
        ok: true,
        json: async () => [
          { id: 42, nome: "Maria Silva", identificador: "123.456.789-01" },
        ],
      } as Response)
      .mockResolvedValueOnce({
        ok: true,
        json: async () => ({ id: 99 }),
      } as Response);

    await registrarConsulta({
      paciente: pacienteValido,
      consulta: consultaValida,
    });

    expect(fetchSpy).toHaveBeenCalledTimes(2);
    expect(fetchSpy).toHaveBeenLastCalledWith(
      expect.stringContaining("/consultas"),
      expect.objectContaining({
        method: "POST",
        body: JSON.stringify({ pacienteId: 42, profissionalId: 1 }),
      }),
    );
  });

  it("registrarConsulta cria paciente quando não existe e trata falhas", async () => {
    const fetchSpy = vi
      .spyOn(globalThis, "fetch")
      .mockResolvedValueOnce({
        ok: true,
        json: async () => [],
      } as Response)
      .mockResolvedValueOnce({
        ok: true,
        json: async () => ({
          id: 55,
          nome: "Maria Silva",
          identificador: "12345678901",
        }),
      } as Response)
      .mockResolvedValueOnce({
        ok: true,
        json: async () => ({ id: 100 }),
      } as Response);

    await registrarConsulta({
      paciente: pacienteValido,
      consulta: consultaValida,
    });

    expect(fetchSpy).toHaveBeenCalledTimes(3);

    fetchSpy
      .mockResolvedValueOnce({ ok: false } as Response)
      .mockResolvedValueOnce({ ok: false } as Response);

    await expect(
      registrarConsulta({ paciente: pacienteValido, consulta: consultaValida }),
    ).rejects.toThrow("Erro ao cadastrar paciente");

    fetchSpy
      .mockResolvedValueOnce({
        ok: true,
        json: async () => [
          { id: 55, nome: "Maria Silva", identificador: "12345678901" },
        ],
      } as Response)
      .mockResolvedValueOnce({ ok: false } as Response);

    await expect(
      registrarConsulta({ paciente: pacienteValido, consulta: consultaValida }),
    ).rejects.toThrow("Erro ao cadastrar consulta");

    await expect(
      registrarConsulta({
        paciente: pacienteValido,
        consulta: { ...consultaValida, profissionalId: "invalido" },
      }),
    ).rejects.toThrow("ID de atendimento inválido");
  });
});