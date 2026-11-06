/**
 * Tracks auto-saves across the app, so that:
 *  - opening an item waits for a save of that same item that is still running, and
 *  - signing out first finishes every pending and running save.
 */
const running = new Map<string, Promise<unknown>>();
const flushers = new Set<() => Promise<unknown>>();

const settle = (promise: Promise<unknown>): Promise<void> => promise.then(
  () => undefined,
  () => undefined,
);

export const pendingSaves = {
  /** Registers the save work for `key`; it stays tracked until it settles. */
  track<T>(key: string, work: Promise<T>): Promise<T> {
    running.set(key, work);
    void settle(work).then(() => {
      if (running.get(key) === work) {
        running.delete(key);
      }
    });
    return work;
  },

  /** Resolves when no save of `key` is running (never rejects). */
  waitFor(key: string): Promise<void> {
    const work = running.get(key);
    return work ? settle(work) : Promise.resolve();
  },

  /** An open editor registers how to save its pending edits now. Returns the unregister function. */
  registerFlusher(flush: () => Promise<unknown>): () => void {
    flushers.add(flush);
    return () => {
      flushers.delete(flush);
    };
  },

  /** Saves everything pending in open editors and waits for all running saves. Never rejects. */
  async flushAll(): Promise<void> {
    await Promise.all([...flushers].map((flush) => settle(flush())));
    await Promise.all([...running.values()].map(settle));
  },
};
