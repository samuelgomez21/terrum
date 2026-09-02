import { apiRequest } from '../../shared/api/httpClient';
import type { CreateUserPayload, PageResponse, UserRole, UserSummary } from '../../shared/types/domain';

export function getUsers(
  filters: { search?: string; role?: UserRole | ''; enabled?: string; page?: number; size?: number },
  onUnauthorized?: () => void,
): Promise<PageResponse<UserSummary>> {
  const params = new URLSearchParams();
  if (filters.search) params.set('search', filters.search);
  if (filters.role) params.set('role', filters.role);
  if (filters.enabled) params.set('enabled', filters.enabled);
  params.set('page', String(filters.page ?? 0));
  params.set('size', String(filters.size ?? 10));

  return apiRequest<PageResponse<UserSummary>>(`/admin/users?${params.toString()}`, {}, { onUnauthorized });
}

export function createUser(payload: CreateUserPayload, onUnauthorized?: () => void): Promise<UserSummary> {
  return apiRequest<UserSummary>('/admin/users', {
    method: 'POST',
    body: JSON.stringify(payload),
  }, { onUnauthorized });
}


export function updateUser(id: number, payload: Partial<CreateUserPayload>, onUnauthorized?: () => void): Promise<UserSummary> {
  return apiRequest<UserSummary>(`/admin/users/${id}`, { method: 'PATCH', body: JSON.stringify(payload) }, { onUnauthorized });
}

export function resendInvitation(id: number, onUnauthorized?: () => void): Promise<{ message: string }> {
  return apiRequest(`/admin/users/${id}/resend-invitation`, { method: 'POST' }, { onUnauthorized });
}
