import { TEXT } from '../../../shared/config/constants';

/** Today in the browser's time zone, as yyyy-mm-dd. */
export const todayIso = (): string => {
  const now = new Date();
  const pad = (n: number) => String(n).padStart(2, '0');
  return `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())}`;
};

/**
 * The owner date of a new SOP may not be in the past (yyyy-mm-dd compares as text). Saved SOPs
 * keep their date. The approval and effective dates are set by the server on approval.
 */
export const ownerDateError = (owner: string | null, today = todayIso()): string | undefined =>
  owner && owner < today ? TEXT.dates.notPast : undefined;
