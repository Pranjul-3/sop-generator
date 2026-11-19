export const APP_CONFIG = {
  apiBaseUrl: import.meta.env.VITE_API_BASE_URL ?? '',
  toastDurationMs: 5000,
  errorToastDurationMs: 5000,
  contextMaxLength: 2000,
  elapsedTickMs: 1000,
  internalEmailDomain: 'malomatia.com',
  adminRole: 'sop-admin',
  approverRole: 'sop-approver',
  /** Roles that may create SOPs (same as the backend's security.author-roles). */
  authorRoles: ['sop-author', 'sop-admin'],
  logoUrl: '/brand/malomatia-logo.jpg',
  /** Seconds after which each generation progress step starts (approximate). */
  progressStepStartSeconds: [0, 4, 10, 35],
} as const;
