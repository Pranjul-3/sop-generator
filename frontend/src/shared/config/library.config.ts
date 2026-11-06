/** Saved SOPs: list paging and auto-save timing. */
export const LIBRARY_CONFIG = {
  /** Multiples of 12, so pages fill 2, 3 or 4 card columns evenly. */
  pageSizeOptions: [12, 24, 48, 96] as const,
  defaultPageSize: 12,
  /** Wait after the last keystroke before searching (ms). */
  searchDebounceMs: 300,
  /** Wait after the last edit before saving (ms). */
  autosaveDelayMs: 1200,
  /** Largest save sent while the page closes (browsers allow about 64 KB for keepalive requests). */
  exitSaveMaxBytes: 60_000,
} as const;
