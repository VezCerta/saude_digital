import { apiClient } from "./api";

export type LoginResponse = {
  accessToken: string;
  usuario: unknown;
};

export function login(email: string, password: string) {
  return apiClient<LoginResponse>("/auth/login", {
    method: "POST",
    body: JSON.stringify({ email, senha: password }),
  });
}
