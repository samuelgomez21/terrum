import { apiRequest } from '../../shared/api/httpClient';
import type { ProjectSummary } from '../../shared/types/domain';

export function getPublicProjects(): Promise<ProjectSummary[]> {
  return apiRequest<ProjectSummary[]>('/public/projects');
}
