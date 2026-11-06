/** URL paths for each page. */
export const ROUTES = {
  home: '/',
  library: '/sops',
  generate: '/sops/new',
  sop: '/sops/:id',
  users: '/users',
} as const;

/** Address of one saved SOP. */
export const sopPath = (id: string): string => `${ROUTES.library}/${encodeURIComponent(id)}`;

/** Where to send people after sign-in when no page was requested. */
export const DEFAULT_ROUTE = ROUTES.library;
