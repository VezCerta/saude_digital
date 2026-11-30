import { render, screen, waitFor } from "@testing-library/react";
import { MemoryRouter, Route, Routes } from "react-router";
import { describe, expect, it } from "vitest";
import { AuthLayout } from "./AuthLayout";
import { MainLayout } from "./MainLayout";

describe("layouts", () => {
  it("AuthLayout renderiza cabeçalho, conteúdo principal e rodapé", () => {
    render(
      <MemoryRouter>
        <AuthLayout>
          <div>Formulário</div>
        </AuthLayout>
      </MemoryRouter>,
    );

    expect(screen.getByText("Saúde Digital")).toBeInTheDocument();
    expect(screen.getByText("Formulário")).toBeInTheDocument();
    expect(screen.getByText("Termos de Uso")).toBeInTheDocument();
  });

  it("MainLayout renderiza Navbar, HeaderBar, children e Footer", () => {
    render(
      <MemoryRouter initialEntries={["/fila"]}>
        <MainLayout>
          <div>Conteúdo principal</div>
        </MainLayout>
      </MemoryRouter>,
    );

    expect(screen.getByText("UBS Centro")).toBeInTheDocument();
    expect(screen.getByRole("link", { name: "Fila" })).toHaveAttribute("href", "/fila");
    expect(screen.getByText("Conteúdo principal")).toBeInTheDocument();
    expect(screen.getByText(/Todos os direitos reservados/)).toBeInTheDocument();
  });

  it("MainLayout redireciona para / quando não há token", async () => {
    localStorage.clear();
    sessionStorage.clear();

    render(
      <MemoryRouter initialEntries={["/fila"]}>
        <Routes>
          <Route path="/" element={<div>Tela de Login</div>} />
          <Route
            path="/fila"
            element={
              <MainLayout>
                <div>Conteúdo protegido</div>
              </MainLayout>
            }
          />
        </Routes>
      </MemoryRouter>,
    );

    expect(screen.queryByText("Conteúdo protegido")).not.toBeInTheDocument();
    await waitFor(() => {
      expect(screen.getByText("Tela de Login")).toBeInTheDocument();
    });
  });
});
