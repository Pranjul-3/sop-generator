import type { GenerateSopRequest, GenerateSopResponse, ReviewSettings } from '../types/sop';
import { getJson, postJson } from './httpClient';

const SOP_BASE = '/api/v1/sop';

export const sopApi = {
  generate: (request: GenerateSopRequest): Promise<GenerateSopResponse> =>
    postJson<GenerateSopResponse>(`${SOP_BASE}/generate`, request),

  suggestName: async (context: string): Promise<string> =>
    (await postJson<{ name: string }>(`${SOP_BASE}/suggest-name`, { context })).name,

  reviewSettings: (): Promise<ReviewSettings> => getJson<ReviewSettings>('/api/v1/settings/review'),
};
