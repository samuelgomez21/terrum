import { apiRequest } from '../../shared/api/httpClient';
import type { PageResponse, ProjectStatus, PublicProjectCard, PublicProjectDetail } from '../../shared/types/domain';

export type PublicProjectFilters = {
  search?: string;
  location?: string;
  status?: ProjectStatus | '';
  featured?: boolean | '';
  page?: number;
  size?: number;
};

export function getPublicProjects(filters: PublicProjectFilters = {}): Promise<PageResponse<PublicProjectCard>> {
  const params = new URLSearchParams();
  if (filters.search) params.set('search', filters.search);
  if (filters.location) params.set('location', filters.location);
  if (filters.status) params.set('status', filters.status);
  if (typeof filters.featured === 'boolean') params.set('featured', String(filters.featured));
  params.set('page', String(filters.page ?? 0));
  params.set('size', String(filters.size ?? 12));

  return apiRequest<PageResponse<PublicProjectCard>>(`/public/projects?${params.toString()}`);
}

export function getPublicProjectBySlug(slug: string): Promise<PublicProjectDetail> {
  return apiRequest<PublicProjectDetail>(`/public/projects/${encodeURIComponent(slug)}`);
}
