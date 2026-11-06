import { AlertCircle, Check, CircleDot } from 'lucide-react';
import { Spinner } from './Spinner';

export type SaveState = 'idle' | 'unsaved' | 'saving' | 'saved' | 'error';

interface SaveIndicatorProps {
  state: SaveState;
  labels: Record<Exclude<SaveState, 'idle'>, string>;
}

/** Small auto-save status: "Saving…", "All changes saved", "Not saved". Hidden before the first edit. */
export function SaveIndicator({ state, labels }: SaveIndicatorProps) {
  if (state === 'idle') {
    return null;
  }
  return (
    <span className={`save-indicator save-indicator--${state}`} role="status" aria-live="polite">
      {state === 'saving' && <Spinner size={12} />}
      {state === 'saved' && <Check size={14} aria-hidden="true" />}
      {state === 'unsaved' && <CircleDot size={14} aria-hidden="true" />}
      {state === 'error' && <AlertCircle size={14} aria-hidden="true" />}
      {labels[state]}
    </span>
  );
}
