import type { SavedSop, SavedSopPage, SavedVersion, SopDocument } from '../types/sop';
import { deleteRequest, getJson, putJson, putJsonKeepalive } from './httpClient';

const BASE = '/api/v1/sops';

export interface SavedSopQuery {
  search: string;
  /** Zero-based. */
  page: number;
  size: number;
  /** All users' SOPs (admins only; ignored for others). */
  everyone: boolean;
}

export const savedSopApi = {
  /** `signal` cancels the request when a newer one replaces it. */
  list: ({ search, page, size, everyone }: SavedSopQuery, signal?: AbortSignal): Promise<SavedSopPage> =>
    getJson<SavedSopPage>(
      `${BASE}?${new URLSearchParams({ search, page: String(page), size: String(size), everyone: String(everyone) }).toString()}`,
      signal,
    ),
  get: (id: string, signal?: AbortSignal): Promise<SavedSop> => getJson<SavedSop>(`${BASE}/${encodeURIComponent(id)}`, signal),
  save: (id: string, document: SopDocument, version: number): Promise<SavedVersion> =>
    putJson<SavedVersion>(`${BASE}/${encodeURIComponent(id)}`, { document, version }),
  /** Last-chance save while the page closes; false when it could not be sent (see putJsonKeepalive). */
  saveOnExit: (id: string, document: SopDocument, version: number, maxBytes: number): boolean =>
    putJsonKeepalive(`${BASE}/${encodeURIComponent(id)}`, { document, version }, maxBytes),
  remove: (id: string): Promise<void> => deleteRequest(`${BASE}/${encodeURIComponent(id)}`),
};
