import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { usersApi } from '../../../shared/api/usersApi';
import { TEXT } from '../../../shared/config/constants';
import { USERS_CONFIG } from '../../../shared/config/users.config';
import { useDebouncedValue } from '../../../shared/hooks';
import { errorMessage } from '../../../shared/lib/errors';
import type { CreatedUserResponse, ManagedUser, NewUserRequest } from '../../../shared/types/users';
import { useToast } from '../../../shared/ui/toast/useToast';

/** "client": all users loaded once, searched and paged in the browser. "server": each page/search asks the API. */
export type UsersMode = 'client' | 'server';

const matches = (user: ManagedUser, query: string) =>
  `${user.firstName} ${user.lastName} ${user.email}`.toLowerCase().includes(query);

/**
 * Users list with search and pagination. Starts in client mode; switches to server mode
 * automatically when there are more than USERS_CONFIG.clientModeLimit users.
 */
export function useUsers() {
  const toast = useToast();
  const [mode, setMode] = useState<UsersMode>('client');
  const [allUsers, setAllUsers] = useState<ManagedUser[]>([]);
  const [serverRows, setServerRows] = useState<ManagedUser[]>([]);
  const [serverTotal, setServerTotal] = useState(0);
  const [query, setQueryState] = useState('');
  const [page, setPage] = useState(0);
  const [pageSize, setPageSizeState] = useState<number>(USERS_CONFIG.defaultPageSize);
  const [isLoading, setIsLoading] = useState(true);
  const [isAdding, setIsAdding] = useState(false);
  const [deletingId, setDeletingId] = useState<string | null>(null);
  const [approverExists, setApproverExists] = useState(false);
  const debouncedQuery = useDebouncedValue(query.trim(), USERS_CONFIG.searchDebounceMs);
  const requestId = useRef(0);

  /** Loads up to the client limit in one call and picks the mode from the total. */
  const loadAll = useCallback(async () => {
    setIsLoading(true);
    try {
      const first = await usersApi.search({ search: '', page: 0, size: USERS_CONFIG.clientModeLimit });
      setApproverExists(first.approverExists);
      if (first.total <= USERS_CONFIG.clientModeLimit) {
        setMode('client');
        setAllUsers(first.items);
      } else {
        setMode('server');
      }
    } catch (error) {
      toast.error(errorMessage(error));
    } finally {
      setIsLoading(false);
    }
  }, [toast]);

  const loadServerPage = useCallback(async () => {
    const id = ++requestId.current;
    setIsLoading(true);
    try {
      const result = await usersApi.search({ search: debouncedQuery, page, size: pageSize });
      if (id === requestId.current) {
        setServerRows(result.items);
        setApproverExists(result.approverExists);
        setServerTotal(result.total);
      }
    } catch (error) {
      toast.error(errorMessage(error));
    } finally {
      if (id === requestId.current) {
        setIsLoading(false);
      }
    }
  }, [debouncedQuery, page, pageSize, toast]);

  useEffect(() => {
    void loadAll();
  }, [loadAll]);

  // Server mode: a new search starts on page 1 with a single request.
  const lastServerQuery = useRef(debouncedQuery);
  useEffect(() => {
    if (mode !== 'server') {
      return;
    }
    if (debouncedQuery !== lastServerQuery.current) {
      lastServerQuery.current = debouncedQuery;
      if (page !== 0) {
        setPage(0);
        return;
      }
    }
    void loadServerPage();
  }, [mode, debouncedQuery, page, loadServerPage]);

  // Client mode: filter and slice in the browser.
  const filtered = useMemo(() => {
    const q = query.trim().toLowerCase();
    return q ? allUsers.filter((user) => matches(user, q)) : allUsers;
  }, [allUsers, query]);

  const total = mode === 'client' ? filtered.length : serverTotal;
  const rows = mode === 'client' ? filtered.slice(page * pageSize, (page + 1) * pageSize) : serverRows;

  // Keep the page in range after deletes or a smaller result set.
  useEffect(() => {
    const lastPage = Math.max(0, Math.ceil(total / pageSize) - 1);
    if (page > lastPage && !isLoading) {
      setPage(lastPage);
    }
  }, [total, pageSize, page, isLoading]);

  const setQuery = useCallback(
    (value: string) => {
      setQueryState(value);
      // Client mode resets the page at once; server mode resets it when the debounced search runs.
      if (mode === 'client') {
        setPage(0);
      }
    },
    [mode],
  );

  const setPageSize = useCallback((size: number) => {
    setPageSizeState(size);
    setPage(0);
  }, []);

  const refresh = useCallback(async () => {
    if (mode === 'server') {
      await loadServerPage();
    } else {
      await loadAll();
    }
  }, [mode, loadServerPage, loadAll]);

  const addUser = useCallback(
    async (request: NewUserRequest): Promise<CreatedUserResponse | null> => {
      setIsAdding(true);
      try {
        const created = await usersApi.add(request);
        if (created.user.role === 'APPROVER') {
          setApproverExists(true);
        }
        if (mode === 'client' && allUsers.length + 1 <= USERS_CONFIG.clientModeLimit) {
          setAllUsers((current) => [created.user, ...current]);
        } else {
          await loadAll();
        }
        toast.success(TEXT.users.added(created.user.email));
        return created;
      } catch (error) {
        toast.error(errorMessage(error));
        return null;
      } finally {
        setIsAdding(false);
      }
    },
    [mode, allUsers.length, loadAll, toast],
  );

  const removeUser = useCallback(
    async (user: ManagedUser) => {
      setDeletingId(user.id);
      try {
        await usersApi.remove(user.id);
        if (user.role === 'APPROVER') {
          setApproverExists(false);
        }
        if (mode === 'client') {
          setAllUsers((current) => current.filter((u) => u.id !== user.id));
        } else {
          await refresh();
        }
        toast.success(TEXT.users.deleted(user.email));
      } catch (error) {
        toast.error(errorMessage(error));
      } finally {
        setDeletingId(null);
      }
    },
    [mode, refresh, toast],
  );

  return {
    mode,
    rows,
    total,
    hasAnyUsers: mode === 'server' || allUsers.length > 0,
    query,
    setQuery,
    page,
    setPage,
    pageSize,
    setPageSize,
    isLoading,
    isAdding,
    deletingId,
    approverExists,
    addUser,
    removeUser,
    refresh,
  };
}
