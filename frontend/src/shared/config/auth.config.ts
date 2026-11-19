/**
 * Login server settings. Keycloak now; Microsoft Entra ID later by changing these values.
 * By default the login server is reached through this app's own address (the dev server passes
 * /realms on to Keycloak), so sign-in works on localhost and through a shared tunnel link alike.
 */
export const AUTH_CONFIG = {
  authority: import.meta.env.VITE_AUTH_AUTHORITY || `${window.location.origin}/realms/sop-generator`,
  clientId: import.meta.env.VITE_AUTH_CLIENT_ID || 'sop-web',
  scope: 'openid profile email',
} as const;
