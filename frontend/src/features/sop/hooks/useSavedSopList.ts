import { useCallback, useEffect, useRef, useState } from 'react';
import { savedSopApi } from '../../../shared/api/savedSopApi';
import { sopApi } from '../../../shared/api/sopApi';
import { saveBlob } from '../../../shared/lib/download';
import { LIBRARY_CONFIG } from '../../../shared/config/library.config';
import { TEXT } from '../../../shared/config/constants';
import { useDebouncedValue } from '../../../shared/hooks';
import { errorMessage } from '../../../shared/lib/errors';
import type { ExportFormat, SavedSopSummary } from '../../../shared/types/sop';
import { useToast } from '../../../shared/ui/toast/useToast';

export type LibraryScope = 'mine' | 'everyone';

/** Saved SOP list: server-side search and paging, newest first. */
export function useSavedSopList() {
  const toast = useToast();
  const [query, setQueryState] = useState('');
  const [page, setPage] = useState(0);
  const [pageSize, setPageSizeState] = useState<number>(LIBRARY_CONFIG.defaultPageSize);
  const [scope, setScopeState] = useState<LibraryScope>('mine');
  const [rows, setRows] = useState<SavedSopSummary[]>([]);
  const [total, setTotal] = useState(0);
  const [isLoading, setIsLoading] = useState(true);
  const [deletingId, setDeletingId] = useState<string | null>(null);
  const [downloadingId, setDownloadingId] = useState<string | null>(null);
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
      .list({ search, page, size: pageSize, everyone: scope === 'everyone' }, controller.signal)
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
  }, [search, page, pageSize, scope, reloadKey, toast]);

  const setQuery = useCallback((value: string) => setQueryState(value), []);
  const setPageSize = useCallback((size: number) => {
    setPageSizeState(size);
    setPage(0);
  }, []);
  const setScope = useCallback((value: LibraryScope) => {
    setScopeState(value);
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

  /** Loads the saved SOP and downloads it in the company template. */
  const download = useCallback(
    async (sop: SavedSopSummary, format: ExportFormat) => {
      setDownloadingId(sop.id);
      try {
        const saved = await savedSopApi.get(sop.id);
        const file = await sopApi.export(saved.document, format);
        saveBlob(file.blob, file.fileName);
        toast.success(TEXT.toast.exported(file.fileName));
      } catch (error) {
        toast.error(errorMessage(error));
      } finally {
        setDownloadingId(null);
      }
    },
    [toast],
  );

  return { download, downloadingId, rows, total, query, setQuery, hasSearch: search !== '', page, setPage, pageSize, setPageSize, scope, setScope, isLoading, deletingId, remove };
}
