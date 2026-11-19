/** Users page: client-side up to the limit, server-side above it. */
export const USERS_CONFIG = {
  /** Up to this many users are loaded once and searched/paged in the browser. */
  clientModeLimit: 500,
  pageSizeOptions: [10, 25, 50, 100] as const,
  defaultPageSize: 10,
  /** Wait after the last keystroke before searching on the server (ms). */
  searchDebounceMs: 300,
  /** Approver designation, printed on approved SOPs (same limit as the backend). */
  designationMaxLength: 100,
} as const;
