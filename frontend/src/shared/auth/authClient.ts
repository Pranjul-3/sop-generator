import { UserManager, WebStorageStateStore, type User } from 'oidc-client-ts';
import { AUTH_CONFIG } from '../config/auth.config';

/**
 * OpenID Connect client (authorization code + PKCE). Tokens are kept in sessionStorage and
 * refreshed silently before they expire.
 */
export const userManager = new UserManager({
  authority: AUTH_CONFIG.authority,
  client_id: AUTH_CONFIG.clientId,
  redirect_uri: `${window.location.origin}/`,
  post_logout_redirect_uri: `${window.location.origin}/`,
  response_type: 'code',
  scope: AUTH_CONFIG.scope,
  automaticSilentRenew: true,
  userStore: new WebStorageStateStore({ store: window.sessionStorage }),
});

const isLoginCallback = (): boolean => {
  const params = new URLSearchParams(window.location.search);
  return params.has('code') && params.has('state');
};

/** Only same-site paths are accepted as a return target. */
const returnPath = (state: unknown): string =>
  typeof state === 'string' && state.startsWith('/') && !state.startsWith('//') ? state : window.location.pathname;

let sessionPromise: Promise<User | null> | null = null;

async function loadSession(): Promise<User | null> {
  if (isLoginCallback()) {
    // The one-time login code in the URL can be used only once, so clear it right after.
    const user = await userManager.signinRedirectCallback();
    // Go back to the page that was open before sign-in (kept in the login state).
    window.history.replaceState({}, document.title, returnPath(user.state));
    return user;
  }
  const user = await userManager.getUser();
  return user && !user.expired ? user : null;
}

/**
 * Finishes a login redirect if there is one, then returns the current user (or null).
 * The work runs once per page load and the result is shared, because React may call this twice.
 */
export function restoreSession(): Promise<User | null> {
  sessionPromise ??= loadSession().catch((error: unknown) => {
    sessionPromise = null;
    throw error;
  });
  return sessionPromise;
}

/** Last valid token, for the rare request that must be sent synchronously (while the page closes). */
let cachedToken: { value: string; expiresAt: number } | null = null;

export async function getAccessToken(): Promise<string | null> {
  const user = await userManager.getUser();
  if (!user || user.expired) {
    cachedToken = null;
    return null;
  }
  cachedToken = { value: user.access_token, expiresAt: (user.expires_at ?? 0) * 1000 };
  return user.access_token;
}

/** The token from the last API call, if it has not expired. Synchronous; may be null. */
export function getCachedAccessToken(): string | null {
  return cachedToken && cachedToken.expiresAt > Date.now() ? cachedToken.value : null;
}

export const signIn = (): Promise<void> =>
  userManager.signinRedirect({ state: `${window.location.pathname}${window.location.search}` });

export const signOut = (): Promise<void> => userManager.signoutRedirect();
