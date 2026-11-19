import { ROUTES } from '../../../shared/config/routes.config';

/**
 * The SOP list keeps its tab, status filter, search and page in the address (?scope=…&status=…).
 * The last one is remembered for this browser tab, so "Back" from an SOP returns to the same view.
 */
const KEY = 'sop-list-query';

export const rememberListQuery = (query: string): void => {
  try {
    sessionStorage.setItem(KEY, query);
  } catch {
    // Storage blocked (private mode): Back simply opens the default view.
  }
};

/** The list address with the last view, e.g. "/sops?status=APPROVED". */
export const listPath = (): string => {
  let query = '';
  try {
    query = sessionStorage.getItem(KEY) ?? '';
  } catch {
    query = '';
  }
  return query ? `${ROUTES.library}?${query}` : ROUTES.library;
};
