import { useCallback, useEffect, useRef, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { savedSopApi } from '../../../shared/api/savedSopApi';
import { LIBRARY_CONFIG } from '../../../shared/config/library.config';
import { APPROVER_STATUS_FILTERS, OWNER_STATUS_FILTERS, type StatusFilter } from '../../../shared/config/workflow.config';
import { TEXT } from '../../../shared/config/constants';
import { useDebouncedValue } from '../../../shared/hooks';
import { errorMessage } from '../../../shared/lib/errors';
import type { SavedSopSummary } from '../../../shared/types/sop';
import { useToast } from '../../../shared/ui/toast/useToast';
import { rememberListQuery } from '../model/listLocation';

export type LibraryScope = 'mine' | 'everyone';

const SCOPES: readonly LibraryScope[] = ['mine', 'everyone'];

/** A value from the address, if it is one of the allowed ones. */
const pick = <T extends string>(value: string | null, allowed: readonly T[]): T | undefined =>
  allowed.find((item) => item === value);

const wholeNumber = (value: string | null, min: number): number | undefined => {
  const n = Number(value);
  return value !== null && Number.isInteger(n) && n >= min ? n : undefined;
};

/**
 * Saved SOP list: server-side search and paging, newest first. The approver's list is filtered by
 * status (starting with the SOPs waiting for approval); others choose Mine or Everyone.
 * The view (scope, status, search, page, page size) is kept in the address, so going back to the
 * list (browser Back or the page's back arrow) shows the same tab.
 */
export function useSavedSopList(isApprover: boolean) {
  const toast = useToast();
  const [params, setParams] = useSearchParams();
  const filters = isApprover ? APPROVER_STATUS_FILTERS : OWNER_STATUS_FILTERS;
  const [query, setQueryState] = useState(() => params.get('q') ?? '');
  const [page, setPage] = useState(() => (wholeNumber(params.get('page'), 1) ?? 1) - 1);
  const [pageSize, setPageSizeState] = useState<number>(() => {
    const size = wholeNumber(params.get('size'), 1);
    return LIBRARY_CONFIG.pageSizeOptions.find((option) => option === size) ?? LIBRARY_CONFIG.defaultPageSize;
  });
  const [scope, setScopeState] = useState<LibraryScope>(() => pick(params.get('scope'), SCOPES) ?? 'mine');
  const [statusFilter, setStatusFilterState] = useState<StatusFilter>(
    () => pick(params.get('status'), filters) ?? filters[0] ?? 'ALL',
  );
  const [rows, setRows] = useState<SavedSopSummary[]>([]);
  const [total, setTotal] = useState(0);
  const [isLoading, setIsLoading] = useState(true);
  const [deletingId, setDeletingId] = useState<string | null>(null);
  const [reloadKey, setReloadKey] = useState(0);
  const search = useDebouncedValue(query.trim(), LIBRARY_CONFIG.searchDebounceMs);

  // A new search starts on page 1. Done here (when the debounced search changes), not on each
  // keystroke, so typing never fetches the old search on page 1 first.
  const lastSearch = useRef(search);

  useEffect(() => {
    if (search !== lastSearch.current) {
      lastSearch.current = search;
      if (page !== 0) {
        setPage(0);
        return;
      }
    }
    // Each request is cancelled when a newer one starts (or the page is left), so the server and
    // network skip superseded work and an older answer can never replace a newer one.
    const controller = new AbortController();
    const cancelled = () => controller.signal.aborted;
    setIsLoading(true);
    savedSopApi
      .list(
        { search, page, size: pageSize, everyone: scope === 'everyone',
          // Other people's SOPs are always approved, so the status filter applies to your own (or the approver's) list.
          status: statusFilter === 'ALL' || (!isApprover && scope === 'everyone') ? null : statusFilter },
        controller.signal,
      )
      .then((result) => {
        if (cancelled()) {
          return;
        }
        // Deleting the last row of a page: step back a page.
        if (result.items.length === 0 && page > 0) {
          setPage(page - 1);
          return;
        }
        setRows(result.items);
        setTotal(result.total);
      })
      .catch((error: unknown) => {
        if (!cancelled()) {
          toast.error(errorMessage(error));
        }
      })
      .finally(() => {
        if (!cancelled()) {
          setIsLoading(false);
        }
      });
    return () => controller.abort();
  }, [search, page, pageSize, scope, statusFilter, isApprover, reloadKey, toast]);

  // Keep the view in the address (replacing, so it adds no history entries) and remember it for "Back".
  useEffect(() => {
    const next = new URLSearchParams();
    if (!isApprover && scope !== 'mine') next.set('scope', scope);
    if (statusFilter !== filters[0]) next.set('status', statusFilter);
    if (search) next.set('q', search);
    if (page > 0) next.set('page', String(page + 1));
    if (pageSize !== LIBRARY_CONFIG.defaultPageSize) next.set('size', String(pageSize));
    const text = next.toString();
    rememberListQuery(text);
    setParams(next, { replace: true });
  }, [isApprover, scope, statusFilter, filters, search, page, pageSize, setParams]);

  const setQuery = useCallback((value: string) => setQueryState(value), []);
  const setPageSize = useCallback((size: number) => {
    setPageSizeState(size);
    setPage(0);
  }, []);
  const setScope = useCallback((value: LibraryScope) => {
    setScopeState(value);
    setPage(0);
  }, []);
  const setStatusFilter = useCallback((value: StatusFilter) => {
    setStatusFilterState(value);
    setPage(0);
  }, []);

  const remove = useCallback(
    async (sop: SavedSopSummary) => {
      setDeletingId(sop.id);
      try {
        await savedSopApi.remove(sop.id);
        toast.success(TEXT.library.deleted(sop.sopName));
        setReloadKey((key) => key + 1);
      } catch (error) {
        toast.error(errorMessage(error));
      } finally {
        setDeletingId(null);
      }
    },
    [toast],
  );

  return {
    rows,
    total,
    query,
    setQuery,
    hasSearch: search !== '',
    page,
    setPage,
    pageSize,
    setPageSize,
    scope,
    setScope,
    statusFilter,
    setStatusFilter,
    isLoading,
    deletingId,
    remove,
  };
}
