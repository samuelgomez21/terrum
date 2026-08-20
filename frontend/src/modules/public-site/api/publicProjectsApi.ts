import { apiRequest } from '../../shared/api/httpClient';
import type { LotStatus, PageResponse, ProjectMediaCollection, ProjectStatus, PublicProjectCard, PublicProjectDetail, PublicProjectLots } from '../../shared/types/domain';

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

export function getPublicProjectMedia(slug: string): Promise<ProjectMediaCollection> {
  return apiRequest<ProjectMediaCollection>(`/public/projects/${encodeURIComponent(slug)}/media`);
}

export function getPublicProjectLots(
  slug: string,
  filters: { status?: LotStatus | ''; areaMin?: string; areaMax?: string; priceMin?: string; priceMax?: string; search?: string; page?: number; size?: number } = {},
): Promise<PublicProjectLots> {
  const params = new URLSearchParams();
  if (filters.status) params.set('status', filters.status);
  if (filters.areaMin) params.set('areaMin', filters.areaMin);
  if (filters.areaMax) params.set('areaMax', filters.areaMax);
  if (filters.priceMin) params.set('priceMin', filters.priceMin);
  if (filters.priceMax) params.set('priceMax', filters.priceMax);
  if (filters.search) params.set('search', filters.search);
  params.set('page', String(filters.page ?? 0));
  params.set('size', String(filters.size ?? 12));

  return apiRequest<PublicProjectLots>(`/public/projects/${encodeURIComponent(slug)}/lots?${params.toString()}`);
}
