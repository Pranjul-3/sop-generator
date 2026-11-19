import { TEXT } from '../../../shared/config/constants';

/** yyyy-mm-dd strings (compare as text), or null/'' for "not set". */
export interface SopDates {
  owner: string | null;
  approval: string | null;
  effective: string | null;
}

export type DateField = keyof SopDates;

/** Today in the browser's time zone, as yyyy-mm-dd. */
export const todayIso = (): string => {
  const now = new Date();
  const pad = (n: number) => String(n).padStart(2, '0');
  return `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())}`;
};

const latest = (...dates: ReadonlyArray<string | null | undefined>): string =>
  dates.filter((d): d is string => Boolean(d)).sort().at(-1) ?? '';

/**
 * Bounds for the date pickers: nothing before today, owner ≤ approval ≤ effective.
 * The effective date needs an approval date first (see effectiveLocked).
 * Returns min/max attributes for each field.
 */
export const dateLimits = ({ owner, approval }: SopDates, today = todayIso()) => ({
  owner: { min: today, max: approval || undefined },
  approval: { min: latest(today, owner) },
  effective: { min: latest(today, approval) },
});

/**
 * Problems per field. `allowPast` is for saved SOPs, whose dates may already have passed;
 * new SOPs may not use past dates.
 */
export const dateErrors = ({ owner, approval, effective }: SopDates, allowPast = false, today = todayIso()) => {
  const D = TEXT.dates;
  const errors: Partial<Record<DateField, string>> = {};
  if (!allowPast) {
    if (owner && owner < today) errors.owner = D.notPast;
    if (approval && approval < today) errors.approval = D.notPast;
    if (effective && effective < today) errors.effective = D.notPast;
  }
  if (effective && !approval) errors.effective ??= D.effectiveNeedsApproval;
  if (owner && approval && owner > approval) errors.owner ??= D.ownerAfterApproval;
  if (approval && effective && effective < approval) errors.effective ??= D.effectiveBeforeApproval;
  return errors;
};

export const datesInOrder = (dates: SopDates): boolean => Object.keys(dateErrors(dates, true)).length === 0;

/** No approval date yet: the effective date stays empty and locked. */
export const effectiveLocked = ({ approval }: SopDates): boolean => !approval;
