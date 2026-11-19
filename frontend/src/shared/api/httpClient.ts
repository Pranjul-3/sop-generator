import { getAccessToken, getCachedAccessToken, signIn } from '../auth/authClient';
import { APP_CONFIG } from '../config/app.config';
import { TEXT } from '../config/constants';

const UNAUTHORIZED = 401;
const REQUEST_ID_HEADER = 'X-Request-Id';

/** Error with a user-safe message (from the backend's ProblemDetail when available). */
export class ApiError extends Error {
  constructor(
    message: string,
    readonly status: number,
    readonly code?: string,
    /** Backend request ID (X-Request-Id); find it in the server logs to see what happened. */
    readonly requestId?: string,
  ) {
    super(message);
    this.name = 'ApiError';
  }
}

interface ProblemDetail {
  detail?: string;
  code?: string;
  requestId?: string;
}

function isProblemDetail(value: unknown): value is ProblemDetail {
  return typeof value === 'object' && value !== null && ('detail' in value || 'code' in value);
}

async function toApiError(response: Response): Promise<ApiError> {
  const headerId = response.headers.get(REQUEST_ID_HEADER) ?? undefined;
  try {
    const body: unknown = await response.json();
    if (isProblemDetail(body) && body.detail) {
      return new ApiError(body.detail, response.status, body.code, body.requestId ?? headerId);
    }
  } catch {
    // Response had no JSON body; fall through to the generic message.
  }
  return new ApiError(TEXT.errors.unexpected, response.status, undefined, headerId);
}

/** Sends a request with the user's access token. A 401 means the session ended: sign in again. */
async function send(path: string, init: RequestInit): Promise<Response> {
  const token = await getAccessToken();
  const headers = new Headers(init.headers);
  if (token) {
    headers.set('Authorization', `Bearer ${token}`);
  }
  let response: Response;
  try {
    response = await fetch(`${APP_CONFIG.apiBaseUrl}${path}`, { ...init, headers });
  } catch (error) {
    // A cancelled request (AbortController) is not a network problem: pass it on unchanged.
    if (init.signal?.aborted) {
      throw error;
    }
    throw new ApiError(TEXT.errors.network, 0);
  }
  if (response.status === UNAUTHORIZED) {
    void signIn();
    throw new ApiError(TEXT.auth.sessionExpired, UNAUTHORIZED);
  }
  if (!response.ok) {
    throw await toApiError(response);
  }
  return response;
}

/** GET returning JSON. Pass `signal` to cancel the request (e.g. when a newer search starts). */
export async function getJson<TResponse>(path: string, signal?: AbortSignal): Promise<TResponse> {
  const response = await send(path, { method: 'GET', signal });
  return (await response.json()) as TResponse;
}

export async function postJson<TResponse>(path: string, body: unknown): Promise<TResponse> {
  const response = await send(path, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(body),
  });
  return (await response.json()) as TResponse;
}

export async function putJson<TResponse>(path: string, body: unknown): Promise<TResponse> {
  const response = await send(path, {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(body),
  });
  return (await response.json()) as TResponse;
}

export async function patchJson<TResponse>(path: string, body: unknown): Promise<TResponse> {
  const response = await send(path, {
    method: 'PATCH',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(body),
  });
  return (await response.json()) as TResponse;
}

/**
 * PUT that the browser finishes even if the page is closing (fetch keepalive). Synchronous, no
 * response is read. Browsers cap keepalive bodies (about 64 KB), so larger bodies are not sent.
 * Returns whether the request was sent.
 */
export function putJsonKeepalive(path: string, body: unknown, maxBytes: number): boolean {
  const token = getCachedAccessToken();
  const json = JSON.stringify(body);
  if (!token || new Blob([json]).size > maxBytes) {
    return false;
  }
  void fetch(`${APP_CONFIG.apiBaseUrl}${path}`, {
    method: 'PUT',
    keepalive: true,
    headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${token}` },
    body: json,
  }).catch(() => undefined);
  return true;
}

export interface DownloadedFile {
  blob: Blob;
  fileName: string;
}

export async function postForFile(path: string, body: unknown, fallbackName: string): Promise<DownloadedFile> {
  const response = await send(path, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(body),
  });
  return { blob: await response.blob(), fileName: fileNameFrom(response) ?? fallbackName };
}

function fileNameFrom(response: Response): string | null {
  const disposition = response.headers.get('Content-Disposition') ?? '';
  const match = /filename="?([^";]+)"?/i.exec(disposition);
  return match?.[1] ?? null;
}

export async function deleteRequest(path: string): Promise<void> {
  await send(path, { method: 'DELETE' });
}
