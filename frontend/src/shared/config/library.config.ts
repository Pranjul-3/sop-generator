/** Saved SOPs: list paging and auto-save timing. */
export const LIBRARY_CONFIG = {
  pageSizeOptions: [10, 25, 50, 100] as const,
  defaultPageSize: 10,
  /** Wait after the last keystroke before searching (ms). */
  searchDebounceMs: 300,
  /** Wait after the last edit before saving (ms). */
  autosaveDelayMs: 1200,
  /** Largest save sent while the page closes (browsers allow about 64 KB for keepalive requests). */
  exitSaveMaxBytes: 60_000,
} as const;
