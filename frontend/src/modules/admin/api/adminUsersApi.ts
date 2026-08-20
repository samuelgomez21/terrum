import { apiRequest } from '../../shared/api/httpClient';
import type { CreateUserPayload, PageResponse, UserRole, UserSummary } from '../../shared/types/domain';

export function getUsers(
  token: string,
  filters: { search?: string; role?: UserRole | ''; enabled?: string; page?: number; size?: number },
  onUnauthorized?: () => void,
): Promise<PageResponse<UserSummary>> {
  const params = new URLSearchParams();
  if (filters.search) params.set('search', filters.search);
  if (filters.role) params.set('role', filters.role);
  if (filters.enabled) params.set('enabled', filters.enabled);
  params.set('page', String(filters.page ?? 0));
  params.set('size', String(filters.size ?? 10));

  return apiRequest<PageResponse<UserSummary>>(`/admin/users?${params.toString()}`, {}, { token, onUnauthorized });
}

export function createUser(token: string, payload: CreateUserPayload, onUnauthorized?: () => void): Promise<UserSummary> {
  return apiRequest<UserSummary>('/admin/users', {
    method: 'POST',
    body: JSON.stringify(payload),
  }, { token, onUnauthorized });
}
