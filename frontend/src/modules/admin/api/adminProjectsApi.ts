import { apiRequest } from '../../shared/api/httpClient';
import type { AdminDashboard, AdminLot, CreateProjectPayload, LotStatus, PageResponse, ProjectMedia, ProjectMediaCollection, ProjectStatus, ProjectSummary, UpdateProjectPayload, UpsertLotPayload } from '../../shared/types/domain';

export function createProject(payload: CreateProjectPayload, onUnauthorized?: () => void): Promise<ProjectSummary> {
  return apiRequest<ProjectSummary>('/admin/projects', {
    method: 'POST',
    body: JSON.stringify(payload),
  }, { onUnauthorized });
}

export function getAdminProjects(
  filters: { search?: string; status?: ProjectStatus | ''; page?: number; size?: number },
  onUnauthorized?: () => void,
): Promise<PageResponse<ProjectSummary>> {
  const params = new URLSearchParams();
  if (filters.search) params.set('search', filters.search);
  if (filters.status) params.set('status', filters.status);
  params.set('page', String(filters.page ?? 0));
  params.set('size', String(filters.size ?? 10));

  return apiRequest<PageResponse<ProjectSummary>>(`/admin/projects?${params.toString()}`, {}, { onUnauthorized });
}

export function getAdminDashboard(onUnauthorized?: () => void): Promise<AdminDashboard> {
  return apiRequest<AdminDashboard>('/admin/projects/dashboard', {}, { onUnauthorized });
}

export function getAdminProject(id: number, onUnauthorized?: () => void): Promise<ProjectSummary> {
  return apiRequest<ProjectSummary>(`/admin/projects/${id}`, {}, { onUnauthorized });
}

export function updateProject(id: number, payload: UpdateProjectPayload, onUnauthorized?: () => void): Promise<ProjectSummary> {
  return apiRequest<ProjectSummary>(`/admin/projects/${id}`, { method: 'PUT', body: JSON.stringify(payload) }, { onUnauthorized });
}

export function deleteProject(id: number, onUnauthorized?: () => void): Promise<void> {
  return apiRequest<void>(`/admin/projects/${id}`, { method: 'DELETE' }, { onUnauthorized });
}

export function getAdminLots(projectId: number, filters: { search?: string; status?: LotStatus | ''; page?: number; size?: number }, onUnauthorized?: () => void): Promise<PageResponse<AdminLot>> {
  const params = new URLSearchParams();
  if (filters.search) params.set('search', filters.search);
  if (filters.status) params.set('status', filters.status);
  params.set('page', String(filters.page ?? 0));
  params.set('size', String(filters.size ?? 10));
  return apiRequest<PageResponse<AdminLot>>(`/admin/projects/${projectId}/lots?${params.toString()}`, {}, { onUnauthorized });
}

export function createLot(projectId: number, payload: UpsertLotPayload, onUnauthorized?: () => void): Promise<AdminLot> {
  return apiRequest<AdminLot>(`/admin/projects/${projectId}/lots`, { method: 'POST', body: JSON.stringify(payload) }, { onUnauthorized });
}

export function updateLot(lotId: number, payload: UpsertLotPayload, onUnauthorized?: () => void): Promise<AdminLot> {
  return apiRequest<AdminLot>(`/admin/lots/${lotId}`, { method: 'PUT', body: JSON.stringify(payload) }, { onUnauthorized });
}

export function deleteLot(lotId: number, onUnauthorized?: () => void): Promise<void> {
  return apiRequest<void>(`/admin/lots/${lotId}`, { method: 'DELETE' }, { onUnauthorized });
}

export function updateLotStatus(lotId: number, status: LotStatus, onUnauthorized?: () => void): Promise<AdminLot> {
  return apiRequest<AdminLot>(`/admin/lots/${lotId}/status`, { method: 'PATCH', body: JSON.stringify({ status }) }, { onUnauthorized });
}

export function getProjectMedia(projectId: number, onUnauthorized?: () => void): Promise<ProjectMediaCollection> {
  return apiRequest<ProjectMediaCollection>(`/admin/projects/${projectId}/media`, {}, { onUnauthorized });
}

export function uploadProjectMedia(projectId: number, kind: 'cover' | 'gallery' | 'plan', file: File, onUnauthorized?: () => void): Promise<ProjectMedia> {
  const formData = new FormData();
  formData.append('file', file);
  return apiRequest<ProjectMedia>(`/admin/projects/${projectId}/media/${kind}`, { method: 'POST', body: formData }, { onUnauthorized });
}

export function deleteProjectMedia(projectId: number, documentId: number, onUnauthorized?: () => void): Promise<void> {
  return apiRequest<void>(`/admin/projects/${projectId}/media/${documentId}`, { method: 'DELETE' }, { onUnauthorized });
}

export function deleteProjectCover(projectId: number, onUnauthorized?: () => void): Promise<void> {
  return apiRequest<void>(`/admin/projects/${projectId}/media/cover`, { method: 'DELETE' }, { onUnauthorized });
}

export function deleteProjectPlan(projectId: number, onUnauthorized?: () => void): Promise<void> {
  return apiRequest<void>(`/admin/projects/${projectId}/media/plan`, { method: 'DELETE' }, { onUnauthorized });
}
