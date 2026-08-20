import { apiRequest } from '../../shared/api/httpClient';
import type { LoginResponse } from '../../shared/types/domain';

export function login(email: string, password: string): Promise<LoginResponse> {
  return apiRequest<LoginResponse>('/auth/login', {
    method: 'POST',
    body: JSON.stringify({ email, password }),
  });
}
