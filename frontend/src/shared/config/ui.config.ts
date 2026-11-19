/** General UI timings and sizes. */
export const UI_CONFIG = {
  /** How long a copy button shows its "copied" state (ms). */
  copiedResetMs: 2000,
  /** Placeholder rows shown while a table loads. */
  tableSkeletonRows: 3,
  /** How long the 'character not allowed' message stays visible (ms). */
  inputRejectMessageMs: 2500,
} as const;

/** Longest text shown before it is cut with "…" (the full text shows on hover). Characters. */
export const TRUNCATE = {
  sopName: 50,
  clientName: 30,
  email: 32,
  /** The task in the SOP list's details panel. */
  task: 160,
} as const;
