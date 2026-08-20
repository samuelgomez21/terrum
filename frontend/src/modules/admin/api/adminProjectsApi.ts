import { apiRequest } from '../../shared/api/httpClient';
import type { CreateProjectPayload, PageResponse, ProjectStatus, ProjectSummary } from '../../shared/types/domain';

export function createProject(token: string, payload: CreateProjectPayload, onUnauthorized?: () => void): Promise<ProjectSummary> {
  return apiRequest<ProjectSummary>('/admin/projects', {
    method: 'POST',
    body: JSON.stringify(payload),
  }, { token, onUnauthorized });
}

export function getAdminProjects(
  token: string,
  filters: { search?: string; status?: ProjectStatus | ''; page?: number; size?: number },
  onUnauthorized?: () => void,
): Promise<PageResponse<ProjectSummary>> {
  const params = new URLSearchParams();
  if (filters.search) params.set('search', filters.search);
  if (filters.status) params.set('status', filters.status);
  params.set('page', String(filters.page ?? 0));
  params.set('size', String(filters.size ?? 10));

  return apiRequest<PageResponse<ProjectSummary>>(`/admin/projects?${params.toString()}`, {}, { token, onUnauthorized });
}
