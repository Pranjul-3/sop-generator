/** Login server settings. Keycloak now; Microsoft Entra ID later by changing these values. */
export const AUTH_CONFIG = {
  authority: import.meta.env.VITE_AUTH_AUTHORITY ?? 'http://localhost:8180/realms/sop-generator',
  clientId: import.meta.env.VITE_AUTH_CLIENT_ID ?? 'sop-web',
  scope: 'openid profile email',
} as const;
