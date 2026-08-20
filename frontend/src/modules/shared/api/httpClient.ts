type RequestOptions = {
  token?: string | null;
  onUnauthorized?: () => void;
};

export class ApiError extends Error {
  constructor(
    message: string,
    public readonly status: number,
  ) {
    super(message);
    this.name = 'ApiError';
  }
}

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL ?? 'http://localhost:8080/api/v1';

export async function apiRequest<T>(path: string, init: RequestInit = {}, options: RequestOptions = {}): Promise<T> {
  const headers = new Headers(init.headers);

  if (init.body && !(init.body instanceof FormData) && !headers.has('Content-Type')) {
    headers.set('Content-Type', 'application/json');
  }

  if (options.token) {
    headers.set('Authorization', `Bearer ${options.token}`);
  }

  const response = await fetch(`${API_BASE_URL}${path}`, {
    ...init,
    headers,
  });

  if (response.status === 401) {
    options.onUnauthorized?.();
  }

  if (!response.ok) {
    throw new ApiError(getDefaultErrorMessage(response.status), response.status);
  }

  if (response.status === 204) {
    return undefined as T;
  }

  return response.json() as Promise<T>;
}

function getDefaultErrorMessage(status: number) {
  if (status === 401) return 'La sesión no es válida o expiró.';
  if (status === 403) return 'No tienes permisos para realizar esta acción.';
  if (status >= 500) return 'El servidor no respondió correctamente.';
  return 'No fue posible completar la solicitud.';
}
