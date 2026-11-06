import { useCallback, useEffect, useRef, useState } from 'react';
import { TEXT } from '../config/constants';
import { UI_CONFIG } from '../config/ui.config';
import { useToast } from '../ui/toast/useToast';

/** Copies text to the clipboard and confirms with a toast. `copied` is true briefly after success. */
export function useClipboard() {
  const toast = useToast();
  const [copied, setCopied] = useState(false);
  const timer = useRef<number | undefined>(undefined);

  useEffect(() => () => window.clearTimeout(timer.current), []);

  const copy = useCallback(
    async (text: string, successMessage: string = TEXT.ui.copied) => {
      try {
        await navigator.clipboard.writeText(text);
        setCopied(true);
        window.clearTimeout(timer.current);
        timer.current = window.setTimeout(() => setCopied(false), UI_CONFIG.copiedResetMs);
        toast.success(successMessage);
      } catch {
        toast.error(TEXT.ui.copyFailed);
      }
    },
    [toast],
  );

  return { copy, copied };
}
