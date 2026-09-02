import { apiRequest } from '../../shared/api/httpClient';
import type { ConciergeIntent, ConciergeResponse } from '../../shared/types/domain';

export type ConciergePayload = {
  sessionId?: string;
  message: string;
  currentIntent?: ConciergeIntent;
  page?: number;
  size?: number;
};

export function sendConciergeMessage(payload: ConciergePayload): Promise<ConciergeResponse> {
  return apiRequest<ConciergeResponse>('/public/concierge/messages', {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}
