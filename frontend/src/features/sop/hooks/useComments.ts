import { useCallback, useEffect, useState } from 'react';
import { savedSopApi } from '../../../shared/api/savedSopApi';
import { TEXT } from '../../../shared/config/constants';
import { errorMessage } from '../../../shared/lib/errors';
import type { CommentThread, CommentsSummary } from '../../../shared/types/sop';
import { useToast } from '../../../shared/ui/toast/useToast';

/**
 * Review comment threads of one SOP and the AI summary of all of them (owner and approver only;
 * `enabled` = may see them).
 */
export function useComments(sopId: string, enabled: boolean) {
  const toast = useToast();
  const [threads, setThreads] = useState<CommentThread[]>([]);
  const [summary, setSummary] = useState<CommentsSummary | null>(null);
  const [busyId, setBusyId] = useState<string | null>(null);

  useEffect(() => {
    if (!enabled) {
      setThreads([]);
      return;
    }
    let active = true;
    savedSopApi
      .threads(sopId)
      .then((loaded) => active && setThreads(loaded))
      .catch((error: unknown) => active && toast.error(errorMessage(error)));
    return () => {
      active = false;
    };
  }, [sopId, enabled, toast]);

  // Whether a summary is offered (and is still current) changes with every comment.
  const commentCount = threads.reduce((n, t) => n + t.comments.length, 0);
  useEffect(() => {
    if (!enabled) {
      setSummary(null);
      return;
    }
    let active = true;
    savedSopApi
      .commentsSummary(sopId)
      .then((loaded) => active && setSummary(loaded))
      .catch((error: unknown) => active && toast.error(errorMessage(error)));
    return () => {
      active = false;
    };
  }, [sopId, enabled, commentCount, toast]);

  const replace = (updated: CommentThread) =>
    setThreads((current) => (current.some((t) => t.id === updated.id) ? current.map((t) => (t.id === updated.id ? updated : t)) : [...current, updated]));

  /** Runs a call that returns the updated thread; `key` marks what is busy. Resolves to success. */
  const run = useCallback(
    async (key: string, call: () => Promise<CommentThread>, message: string): Promise<boolean> => {
      setBusyId(key);
      try {
        replace(await call());
        toast.success(message);
        return true;
      } catch (error) {
        toast.error(errorMessage(error));
        return false;
      } finally {
        setBusyId(null);
      }
    },
    [toast],
  );

  const C = TEXT.comments;
  const start = useCallback(
    (anchor: string, quote: string, body: string) => run('new', () => savedSopApi.startThread(sopId, anchor, quote, body), C.added),
    [run, sopId, C],
  );
  const reply = useCallback(
    (threadId: string, body: string) => run(threadId, () => savedSopApi.reply(sopId, threadId, body), C.replied),
    [run, sopId, C],
  );
  const setResolved = useCallback(
    (threadId: string, resolved: boolean) =>
      run(threadId, () => savedSopApi.resolveThread(sopId, threadId, resolved), resolved ? C.resolvedToast : C.reopenedToast),
    [run, sopId, C],
  );

  const summarize = useCallback(async () => {
    setBusyId('summary');
    try {
      setSummary(await savedSopApi.summarizeComments(sopId));
      toast.success(C.summaryReady);
    } catch (error) {
      toast.error(errorMessage(error));
    } finally {
      setBusyId(null);
    }
  }, [sopId, toast, C]);

  /** Open threads whose newest comment is the approver's: the owner must reply before submitting. */
  const unanswered = threads.filter((t) => !t.resolved && t.awaitingOwner).length;

  return { threads, summary, busyId, start, reply, setResolved, summarize, unanswered };
}
