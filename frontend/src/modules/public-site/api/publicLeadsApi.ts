import { apiRequest } from '../../shared/api/httpClient';
import type { CreateLeadPayload, PublicLeadResponse } from '../../shared/types/domain';

export function createPublicLead(payload: CreateLeadPayload): Promise<PublicLeadResponse> {
  return apiRequest<PublicLeadResponse>('/public/leads', {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}
