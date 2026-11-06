import type { CreatedUserResponse, LoginDetails, NewUserRequest, UserPage } from '../types/users';
import { deleteRequest, getJson, postJson } from './httpClient';

const USERS_BASE = '/api/v1/admin/users';

export const usersApi = {
  /** Paged search (page is zero-based). */
  search: ({ search, page, size }: { search: string; page: number; size: number }): Promise<UserPage> =>
    getJson<UserPage>(`${USERS_BASE}?${new URLSearchParams({ search, page: String(page), size: String(size) }).toString()}`),
  add: (request: NewUserRequest): Promise<CreatedUserResponse> => postJson<CreatedUserResponse>(USERS_BASE, request),
  loginDetails: (id: string): Promise<LoginDetails> => getJson<LoginDetails>(`${USERS_BASE}/${encodeURIComponent(id)}/login-details`),
  resetPassword: (id: string): Promise<LoginDetails> =>
    postJson<LoginDetails>(`${USERS_BASE}/${encodeURIComponent(id)}/reset-password`, {}),
  remove: (id: string): Promise<void> => deleteRequest(`${USERS_BASE}/${encodeURIComponent(id)}`),
};
