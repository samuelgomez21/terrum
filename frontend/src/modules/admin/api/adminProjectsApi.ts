import { apiRequest } from '../../shared/api/httpClient';
import type { AdminDashboard, AdminLot, CreateProjectPayload, LotStatus, PageResponse, ProjectMedia, ProjectMediaCollection, ProjectStatus, ProjectSummary, UpdateProjectPayload, UpsertLotPayload } from '../../shared/types/domain';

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

export function getAdminDashboard(token: string, onUnauthorized?: () => void): Promise<AdminDashboard> {
  return apiRequest<AdminDashboard>('/admin/projects/dashboard', {}, { token, onUnauthorized });
}

export function getAdminProject(token: string, id: number, onUnauthorized?: () => void): Promise<ProjectSummary> {
  return apiRequest<ProjectSummary>(`/admin/projects/${id}`, {}, { token, onUnauthorized });
}

export function updateProject(token: string, id: number, payload: UpdateProjectPayload, onUnauthorized?: () => void): Promise<ProjectSummary> {
  return apiRequest<ProjectSummary>(`/admin/projects/${id}`, { method: 'PUT', body: JSON.stringify(payload) }, { token, onUnauthorized });
}

export function deleteProject(token: string, id: number, onUnauthorized?: () => void): Promise<void> {
  return apiRequest<void>(`/admin/projects/${id}`, { method: 'DELETE' }, { token, onUnauthorized });
}

export function getAdminLots(token: string, projectId: number, filters: { search?: string; status?: LotStatus | ''; page?: number; size?: number }, onUnauthorized?: () => void): Promise<PageResponse<AdminLot>> {
  const params = new URLSearchParams();
  if (filters.search) params.set('search', filters.search);
  if (filters.status) params.set('status', filters.status);
  params.set('page', String(filters.page ?? 0));
  params.set('size', String(filters.size ?? 10));
  return apiRequest<PageResponse<AdminLot>>(`/admin/projects/${projectId}/lots?${params.toString()}`, {}, { token, onUnauthorized });
}

export function createLot(token: string, projectId: number, payload: UpsertLotPayload, onUnauthorized?: () => void): Promise<AdminLot> {
  return apiRequest<AdminLot>(`/admin/projects/${projectId}/lots`, { method: 'POST', body: JSON.stringify(payload) }, { token, onUnauthorized });
}

export function updateLot(token: string, lotId: number, payload: UpsertLotPayload, onUnauthorized?: () => void): Promise<AdminLot> {
  return apiRequest<AdminLot>(`/admin/lots/${lotId}`, { method: 'PUT', body: JSON.stringify(payload) }, { token, onUnauthorized });
}

export function deleteLot(token: string, lotId: number, onUnauthorized?: () => void): Promise<void> {
  return apiRequest<void>(`/admin/lots/${lotId}`, { method: 'DELETE' }, { token, onUnauthorized });
}

export function updateLotStatus(token: string, lotId: number, status: LotStatus, onUnauthorized?: () => void): Promise<AdminLot> {
  return apiRequest<AdminLot>(`/admin/lots/${lotId}/status`, { method: 'PATCH', body: JSON.stringify({ status }) }, { token, onUnauthorized });
}

export function getProjectMedia(token: string, projectId: number, onUnauthorized?: () => void): Promise<ProjectMediaCollection> {
  return apiRequest<ProjectMediaCollection>(`/admin/projects/${projectId}/media`, {}, { token, onUnauthorized });
}

export function uploadProjectMedia(token: string, projectId: number, kind: 'cover' | 'gallery' | 'plan', file: File, onUnauthorized?: () => void): Promise<ProjectMedia> {
  const formData = new FormData();
  formData.append('file', file);
  return apiRequest<ProjectMedia>(`/admin/projects/${projectId}/media/${kind}`, { method: 'POST', body: formData }, { token, onUnauthorized });
}

export function deleteProjectMedia(token: string, projectId: number, documentId: number, onUnauthorized?: () => void): Promise<void> {
  return apiRequest<void>(`/admin/projects/${projectId}/media/${documentId}`, { method: 'DELETE' }, { token, onUnauthorized });
}

export function deleteProjectCover(token: string, projectId: number, onUnauthorized?: () => void): Promise<void> {
  return apiRequest<void>(`/admin/projects/${projectId}/media/cover`, { method: 'DELETE' }, { token, onUnauthorized });
}

export function deleteProjectPlan(token: string, projectId: number, onUnauthorized?: () => void): Promise<void> {
  return apiRequest<void>(`/admin/projects/${projectId}/media/plan`, { method: 'DELETE' }, { token, onUnauthorized });
}
