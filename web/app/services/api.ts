/**
 * Cliente HTTP base para comunicação com APIs backend.
 */
import { limparToken } from "./auth";

function getApiBaseUrl(): string {
  if (typeof window === "undefined") {
    return process.env.API_URL || import.meta.env.VITE_API_URL || "http://localhost:3000/api";
  }
  return import.meta.env.VITE_API_URL || "/api";
}

export class ApiError extends Error {
  status: number;
  data?: unknown;

  constructor(status: number, message: string, data?: unknown) {
    super(message);
    this.name = "ApiError";
    this.status = status;
    this.data = data;
  }
}

export async function apiClient<T>(
  endpoint: string,
  options: RequestInit = {}
): Promise<T> {
  const baseUrl = getApiBaseUrl().replace(/\/+$/, "");
  const url = endpoint.startsWith("http") ? endpoint : `${baseUrl}${endpoint}`;

  const headers = new Headers(options.headers);
  if (!headers.has("Content-Type") && !(options.body instanceof FormData)) {
    headers.set("Content-Type", "application/json");
  }

  const response = await fetch(url, {
    ...options,
    headers,
  });

  if (!response.ok) {
    if (response.status === 401) {
      limparToken();
    }
    let errorData: unknown;
    const rawText = await response.text();
    try {
      errorData = JSON.parse(rawText);
    } catch {
      errorData = rawText;
    }

    throw new ApiError(
      response.status,
      `API request failed with status ${response.status}`,
      errorData
    );
  }

  if (response.status === 204) {
    return {} as T;
  }

  return response.json() as Promise<T>;
}
