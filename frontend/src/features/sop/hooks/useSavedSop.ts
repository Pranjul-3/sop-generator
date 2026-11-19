import { useCallback, useEffect, useRef, useState } from 'react';
import { ApiError } from '../../../shared/api/httpClient';
import { savedSopApi } from '../../../shared/api/savedSopApi';
import { LIBRARY_CONFIG } from '../../../shared/config/library.config';
import { TEXT } from '../../../shared/config/constants';
import { errorMessage } from '../../../shared/lib/errors';
import { pendingSaves } from '../../../shared/lib/pendingSaves';
import type { SavedSop, SopDocument, Visibility } from '../../../shared/types/sop';
import { datesInOrder } from '../model/dateRules';
import type { SaveState } from '../../../shared/ui';
import { useToast } from '../../../shared/ui/toast/useToast';

const NOT_FOUND = 404;
const CONFLICT = 409;

export type SavedSopStatus = 'loading' | 'ready' | 'notFound';

/**
 * Loads one saved SOP and saves edits automatically:
 *  - a moment after the user stops typing;
 *  - immediately when the page is left inside the app (the save finishes in the background);
 *  - with a keepalive request when the tab is closed or reloaded;
 *  - before signing out (see AuthProvider).
 * One save runs at a time; edits made meanwhile are saved right after it. Opening an SOP waits
 * for a save of that same SOP that is still running, so it never loads an older version.
 */
export function useSavedSop(id: string) {
  const toast = useToast();
  const [sop, setSop] = useState<SavedSop | null>(null);
  const [document, setDocumentState] = useState<SopDocument | null>(null);
  const [status, setStatus] = useState<SavedSopStatus>('loading');
  const [saveState, setSaveState] = useState<SaveState>('idle');

  const versionRef = useRef(0);
  const pendingRef = useRef<SopDocument | null>(null);
  const runningRef = useRef<Promise<void> | null>(null);
  const timerRef = useRef<number | undefined>(undefined);

  useEffect(() => {
    let cancelled = false;
    setStatus('loading');
    setSop(null);
    setDocumentState(null);
    setSaveState('idle');
    pendingRef.current = null;
    pendingSaves
      .waitFor(id)
      .then(() => savedSopApi.get(id))
      .then((loaded) => {
        if (cancelled) {
          return;
        }
        versionRef.current = loaded.version;
        setSop(loaded);
        setDocumentState(loaded.document);
        setStatus('ready');
      })
      .catch((error: unknown) => {
        if (cancelled) {
          return;
        }
        if (!(error instanceof ApiError && error.status === NOT_FOUND)) {
          toast.error(errorMessage(error));
        }
        setStatus('notFound');
      });
    return () => {
      cancelled = true;
    };
  }, [id, toast]);

  /** Saves until nothing is pending. Stops (keeping the edits pending) on the first error. */
  const saveLoop = useCallback(async (): Promise<void> => {
    while (pendingRef.current) {
      const toSave = pendingRef.current;
      pendingRef.current = null;
      setSaveState('saving');
      try {
        const saved = await savedSopApi.save(id, toSave, versionRef.current);
        versionRef.current = saved.version;
      } catch (error) {
        pendingRef.current ??= toSave;
        setSaveState('error');
        toast.error(error instanceof ApiError && error.status === CONFLICT ? errorMessage(error) : TEXT.reviewPage.saveFailedToast);
        return;
      }
    }
    setSaveState('saved');
  }, [id, toast]);

  /** Saves pending edits now. Resolves when they are saved (or the save failed). */
  const flush = useCallback((): Promise<void> => {
    window.clearTimeout(timerRef.current);
    if (runningRef.current) {
      // A save is running: wait for it, then save whatever is still pending.
      return runningRef.current.then(() => flush());
    }
    if (!pendingRef.current) {
      return Promise.resolve();
    }
    const work = pendingSaves.track(
      id,
      saveLoop().finally(() => {
        runningRef.current = null;
      }),
    );
    runningRef.current = work;
    return work;
  }, [id, saveLoop]);

  // Someone else's SOP is view-only: edits are ignored (the fields are read-only anyway).
  const readOnly = sop !== null && !sop.mine;

  const setDocument = useCallback(
    (next: SopDocument) => {
      if (readOnly) {
        return;
      }
      setDocumentState(next);
      setSaveState('unsaved');
      window.clearTimeout(timerRef.current);
      const { metadata } = next;
      if (!datesInOrder({ owner: metadata.owner.date, approval: metadata.approver.date, effective: metadata.effectiveDate })) {
        // The server would reject it; wait until the dates are fixed (the fields show what is wrong).
        pendingRef.current = null;
        return;
      }
      pendingRef.current = next;
      timerRef.current = window.setTimeout(() => void flush(), LIBRARY_CONFIG.autosaveDelayMs);
    },
    [flush, readOnly],
  );

  const [isChangingVisibility, setIsChangingVisibility] = useState(false);

  /** Owner only. Saves pending edits first, so the version stays in step. */
  const changeVisibility = useCallback(
    async (visibility: Visibility) => {
      if (!sop || readOnly || visibility === sop.visibility) {
        return;
      }
      setIsChangingVisibility(true);
      try {
        await flush();
        const saved = await savedSopApi.setVisibility(id, visibility);
        versionRef.current = saved.version;
        setSop((current) => (current ? { ...current, visibility, version: saved.version } : current));
        toast.success(TEXT.visibility.changed(visibility));
      } catch (error) {
        toast.error(errorMessage(error));
      } finally {
        setIsChangingVisibility(false);
      }
    },
    [sop, readOnly, flush, id, toast],
  );

  useEffect(() => {
    const unregister = pendingSaves.registerFlusher(flush);
    // Closing or reloading the tab: ask first while anything is unsaved...
    const warn = (event: BeforeUnloadEvent) => {
      if (pendingRef.current || runningRef.current) {
        event.preventDefault();
      }
    };
    // ...and if the user leaves anyway, send the last edits with a request the browser finishes.
    const saveOnExit = () => {
      const toSave = pendingRef.current;
      if (toSave && !runningRef.current && savedSopApi.saveOnExit(id, toSave, versionRef.current, LIBRARY_CONFIG.exitSaveMaxBytes)) {
        pendingRef.current = null;
      }
    };
    window.addEventListener('beforeunload', warn);
    window.addEventListener('pagehide', saveOnExit);
    return () => {
      unregister();
      window.removeEventListener('beforeunload', warn);
      window.removeEventListener('pagehide', saveOnExit);
      // Leaving the page inside the app: save now; it finishes in the background.
      void flush();
    };
  }, [flush, id]);

  return { sop, document, setDocument, status, saveState, readOnly, changeVisibility, isChangingVisibility };
}
