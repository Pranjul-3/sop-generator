import type { ExportFormat, GenerateSopRequest, GenerateSopResponse, SopDocument } from '../types/sop';
import { postForFile, postJson, type DownloadedFile } from './httpClient';

const SOP_BASE = '/api/v1/sop';

export const sopApi = {
  generate: (request: GenerateSopRequest): Promise<GenerateSopResponse> =>
    postJson<GenerateSopResponse>(`${SOP_BASE}/generate`, request),

  suggestName: async (context: string): Promise<string> =>
    (await postJson<{ name: string }>(`${SOP_BASE}/suggest-name`, { context })).name,

  export: (document: SopDocument, format: ExportFormat): Promise<DownloadedFile> =>
    postForFile(`${SOP_BASE}/export/${format}`, document, `sop.${format}`),
};
