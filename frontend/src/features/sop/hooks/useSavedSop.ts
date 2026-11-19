import { useCallback, useEffect, useRef, useState } from 'react';
import { ApiError } from '../../../shared/api/httpClient';
import { savedSopApi } from '../../../shared/api/savedSopApi';
import { LIBRARY_CONFIG } from '../../../shared/config/library.config';
import { TEXT } from '../../../shared/config/constants';
import { errorMessage } from '../../../shared/lib/errors';
import { pendingSaves } from '../../../shared/lib/pendingSaves';
import type { SavedSop, SopDocument, Visibility } from '../../../shared/types/sop';
import { sopNameKey } from '../model/sopName';
import type { SaveState } from '../../../shared/ui';
import { useToast } from '../../../shared/ui/toast/useToast';

const NOT_FOUND = 404;
const CONFLICT = 409;

export type SavedSopStatus = 'loading' | 'ready' | 'notFound';

export type WorkflowAction = 'submit' | 'approve' | 'reject' | 'clone';

/**
 * Loads one saved SOP and saves edits automatically:
 *  - a moment after the user stops typing;
 *  - immediately when the page is left inside the app (the save finishes in the background);
 *  - with a keepalive request when the tab is closed or reloaded;
 *  - before signing out (see AuthProvider).
 * One save runs at a time; edits made meanwhile are saved right after it. Opening an SOP waits
 * for a save of that same SOP that is still running, so it never loads an older version.
 *
 * A new SOP name is saved only after it was checked (confirmName); until then the other edits
 * are saved under the current name. Only drafts and rejected SOPs can be edited.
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
  /** The name that may be saved: the stored one, or a new one that was checked. */
  const allowedNameRef = useRef('');
  /** The latest edits as typed (including an unchecked name). */
  const latestRef = useRef<SopDocument | null>(null);
  const [savedName, setSavedName] = useState('');
  /** Same as allowedNameRef, for rendering. */
  const [allowedName, setAllowedName] = useState('');

  useEffect(() => {
    let cancelled = false;
    setStatus('loading');
    setSop(null);
    setDocumentState(null);
    setSaveState('idle');
    pendingRef.current = null;
    latestRef.current = null;
    pendingSaves
      .waitFor(id)
      .then(() => savedSopApi.get(id))
      .then((loaded) => {
        if (cancelled) {
          return;
        }
        versionRef.current = loaded.version;
        allowedNameRef.current = loaded.document.metadata.sopName;
        setAllowedName(loaded.document.metadata.sopName);
        setSavedName(loaded.document.metadata.sopName);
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
        // A rejected SOP can be submitted again once a save changed it.
        setSop((current) => (current ? { ...current, permissions: { ...current.permissions, submit: saved.canSubmit } } : current));
        setSavedName(toSave.metadata.sopName);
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

  // Someone else's SOP, or one waiting for approval / approved: view only (the fields are read-only too).
  const readOnly = sop !== null && !sop.permissions.edit;

  /** Queues `next` for saving, keeping the allowed name while a new one is not checked yet. */
  const queue = useCallback(
    (next: SopDocument) => {
      const nameAllowed = sopNameKey(next.metadata.sopName) === sopNameKey(allowedNameRef.current);
      pendingRef.current = nameAllowed ? next : { ...next, metadata: { ...next.metadata, sopName: allowedNameRef.current } };
      setSaveState('unsaved');
      window.clearTimeout(timerRef.current);
      timerRef.current = window.setTimeout(() => void flush(), LIBRARY_CONFIG.autosaveDelayMs);
    },
    [flush],
  );

  const setDocument = useCallback(
    (next: SopDocument) => {
      if (readOnly) {
        return;
      }
      latestRef.current = next;
      setDocumentState(next);
      queue(next);
    },
    [queue, readOnly],
  );

  /** The new name was checked and is free: save it with the latest edits. */
  const confirmName = useCallback(
    (name: string) => {
      allowedNameRef.current = name.trim();
      setAllowedName(name.trim());
      if (latestRef.current) {
        queue(latestRef.current);
        void flush();
      }
    },
    [queue, flush],
  );

  /** The name shown differs from the saved one and was not checked yet. */
  const nameUnchecked = document !== null && sopNameKey(document.metadata.sopName) !== sopNameKey(allowedName);

  const [busyAction, setBusyAction] = useState<WorkflowAction | null>(null);

  /** Runs a workflow step that returns the updated SOP (pending edits are saved first). */
  const runAction = useCallback(
    async (action: WorkflowAction, call: () => Promise<SavedSop>, successMessage: string): Promise<SavedSop | null> => {
      setBusyAction(action);
      try {
        await flush();
        const updated = await call();
        versionRef.current = updated.version;
        setSop(updated);
        setDocumentState(updated.document);
        toast.success(successMessage);
        return updated;
      } catch (error) {
        toast.error(errorMessage(error));
        return null;
      } finally {
        setBusyAction(null);
      }
    },
    [flush, toast],
  );

  const W = TEXT.workflow;
  const submit = useCallback(
    () => runAction('submit', () => savedSopApi.submit(id, versionRef.current), W.submitted),
    [runAction, id, W],
  );
  const approve = useCallback((note: string) => runAction('approve', () => savedSopApi.approve(id, note), W.approved), [runAction, id, W]);
  const reject = useCallback((reason: string) => runAction('reject', () => savedSopApi.reject(id, reason), W.rejected), [runAction, id, W]);

  /** A new draft copy; resolves to it (or null). The current SOP does not change. */
  const cloneAs = useCallback(
    async (name: string): Promise<SavedSop | null> => {
      setBusyAction('clone');
      try {
        await flush();
        const copy = await savedSopApi.clone(id, name.trim());
        toast.success(W.cloned(copy.document.metadata.sopName));
        return copy;
      } catch (error) {
        toast.error(errorMessage(error));
        return null;
      } finally {
        setBusyAction(null);
      }
    },
    [flush, id, toast, W],
  );

  const [isChangingVisibility, setIsChangingVisibility] = useState(false);

  /** Owner only. Saves pending edits first, so the version stays in step. */
  const changeVisibility = useCallback(
    async (visibility: Visibility) => {
      if (!sop || !sop.permissions.manage || visibility === sop.visibility) {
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
    [sop, flush, id, toast],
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

  return {
    sop,
    document,
    setDocument,
    status,
    saveState,
    readOnly,
    savedName,
    nameUnchecked,
    confirmName,
    changeVisibility,
    isChangingVisibility,
    busyAction,
    submit,
    approve,
    reject,
    cloneAs,
  };
}
