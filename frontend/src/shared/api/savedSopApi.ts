import type { SavedSop, SavedSopPage, SavedVersion, SopDocument, Visibility } from '../types/sop';
import { deleteRequest, getJson, patchJson, putJson, putJsonKeepalive } from './httpClient';

const BASE = '/api/v1/sops';

export interface SavedSopQuery {
  search: string;
  /** Zero-based. */
  page: number;
  size: number;
  /** false: your own SOPs. true: other people's SOPs shared with you (never your own). */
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
  /** Owner only. Returns the new version (send it with the next save). */
  setVisibility: (id: string, visibility: Visibility): Promise<SavedVersion> =>
    patchJson<SavedVersion>(`${BASE}/${encodeURIComponent(id)}/visibility`, { visibility }),
  remove: (id: string): Promise<void> => deleteRequest(`${BASE}/${encodeURIComponent(id)}`),
};
