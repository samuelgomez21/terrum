import { apiRequest } from '../../shared/api/httpClient';
import type { AdminLead, LeadStatus, PageResponse } from '../../shared/types/domain';

export function getAdminLeads(token: string, filters: { status?: LeadStatus | ''; projectId?: string; search?: string; page?: number; size?: number }, onUnauthorized?: () => void): Promise<PageResponse<AdminLead>> {
  const params = new URLSearchParams();
  if (filters.status) params.set('status', filters.status);
  if (filters.projectId) params.set('projectId', filters.projectId);
  if (filters.search) params.set('search', filters.search);
  params.set('page', String(filters.page ?? 0));
  params.set('size', String(filters.size ?? 10));
  return apiRequest<PageResponse<AdminLead>>(`/admin/leads?${params.toString()}`, {}, { token, onUnauthorized });
}

export function updateLeadStatus(token: string, id: number, status: LeadStatus, onUnauthorized?: () => void): Promise<AdminLead> {
  return apiRequest<AdminLead>(`/admin/leads/${id}/status`, { method: 'PATCH', body: JSON.stringify({ status }) }, { token, onUnauthorized });
}
