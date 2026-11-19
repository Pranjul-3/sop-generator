import type { CommentThread, CommentsSummary, ExportFormat, SavedSop, SavedSopPage, SavedVersion, SopDocument, SopStatus, Visibility } from '../types/sop';
import { deleteRequest, getFile, getJson, patchJson, postJson, putJson, putJsonKeepalive, type DownloadedFile } from './httpClient';

const BASE = '/api/v1/sops';
const sopUrl = (id: string, suffix = '') => `${BASE}/${encodeURIComponent(id)}${suffix}`;

export interface SavedSopQuery {
  search: string;
  /** Zero-based. */
  page: number;
  size: number;
  /** false: your own SOPs. true: other people's approved SOPs shared with you. Ignored for the approver. */
  everyone: boolean;
  /** Only this status; null for all. */
  status: SopStatus | null;
}

export const savedSopApi = {
  /** `signal` cancels the request when a newer one replaces it. */
  list: ({ search, page, size, everyone, status }: SavedSopQuery, signal?: AbortSignal): Promise<SavedSopPage> => {
    const params = new URLSearchParams({ search, page: String(page), size: String(size), everyone: String(everyone) });
    if (status) {
      params.set('status', status);
    }
    return getJson<SavedSopPage>(`${BASE}?${params.toString()}`, signal);
  },
  get: (id: string, signal?: AbortSignal): Promise<SavedSop> => getJson<SavedSop>(sopUrl(id), signal),
  /** Whether the user may use this name; `exceptId` = the SOP being renamed. */
  isNameAvailable: async (name: string, exceptId?: string): Promise<boolean> => {
    const params = new URLSearchParams({ name });
    if (exceptId) {
      params.set('exceptId', exceptId);
    }
    return (await getJson<{ available: boolean }>(`${BASE}/name-check?${params.toString()}`)).available;
  },
  save: (id: string, document: SopDocument, version: number): Promise<SavedVersion> =>
    putJson<SavedVersion>(sopUrl(id), { document, version }),
  /** Last-chance save while the page closes; false when it could not be sent (see putJsonKeepalive). */
  saveOnExit: (id: string, document: SopDocument, version: number, maxBytes: number): boolean =>
    putJsonKeepalive(sopUrl(id), { document, version }, maxBytes),
  submit: (id: string, version: number): Promise<SavedSop> => postJson<SavedSop>(sopUrl(id, '/submit'), { version }),
  /** Approver only; the note is optional. */
  approve: (id: string, note: string): Promise<SavedSop> => postJson<SavedSop>(sopUrl(id, '/approve'), { note }),
  /** Approver only; the reason is required. */
  reject: (id: string, reason: string): Promise<SavedSop> => postJson<SavedSop>(sopUrl(id, '/reject'), { note: reason }),
  clone: (id: string, sopName: string): Promise<SavedSop> => postJson<SavedSop>(sopUrl(id, '/clone'), { sopName }),
  /** Approved SOPs only. */
  download: (id: string, format: ExportFormat): Promise<DownloadedFile> => getFile(sopUrl(id, `/export/${format}`), `sop.${format}`),
  threads: (id: string): Promise<CommentThread[]> => getJson<CommentThread[]>(sopUrl(id, '/threads')),
  /** Approver only: comment on one line. */
  startThread: (id: string, anchor: string, quote: string, body: string): Promise<CommentThread> =>
    postJson<CommentThread>(sopUrl(id, '/threads'), { anchor, quote, body }),
  reply: (id: string, threadId: string, body: string): Promise<CommentThread> =>
    postJson<CommentThread>(sopUrl(id, `/threads/${encodeURIComponent(threadId)}/comments`), { body }),
  /** The stored AI summary of all review comments, and whether one is offered. */
  commentsSummary: (id: string): Promise<CommentsSummary> => getJson<CommentsSummary>(sopUrl(id, '/comments-summary')),
  /** Makes (or updates) the summary; the server reuses it until new comments arrive. */
  summarizeComments: (id: string): Promise<CommentsSummary> => postJson<CommentsSummary>(sopUrl(id, '/comments-summary'), {}),
  /** Resolve: owner or approver. Reopen: approver only. */
  resolveThread: (id: string, threadId: string, resolved: boolean): Promise<CommentThread> =>
    patchJson<CommentThread>(sopUrl(id, `/threads/${encodeURIComponent(threadId)}`), { resolved }),
  /** Owner only. Returns the new version (send it with the next save). */
  setVisibility: (id: string, visibility: Visibility): Promise<SavedVersion> =>
    patchJson<SavedVersion>(sopUrl(id, '/visibility'), { visibility }),
  remove: (id: string): Promise<void> => deleteRequest(sopUrl(id)),
};
