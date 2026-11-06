import { useCallback, useEffect, useState } from 'react';
import { sopApi } from '../../../shared/api/sopApi';
import { APP_CONFIG } from '../../../shared/config/app.config';
import { TEXT } from '../../../shared/config/constants';
import { errorMessage } from '../../../shared/lib/errors';
import type { GenerateSopRequest, GenerateSopResponse } from '../../../shared/types/sop';
import { useToast } from '../../../shared/ui/toast/useToast';

/** Calls the generate endpoint and tracks loading state and elapsed time. */
export function useSopGeneration() {
  const toast = useToast();
  const [result, setResult] = useState<GenerateSopResponse | null>(null);
  const [isGenerating, setIsGenerating] = useState(false);
  const [elapsedSeconds, setElapsedSeconds] = useState(0);

  useEffect(() => {
    if (!isGenerating) {
      return undefined;
    }
    setElapsedSeconds(0);
    const timer = window.setInterval(() => setElapsedSeconds((s) => s + 1), APP_CONFIG.elapsedTickMs);
    return () => window.clearInterval(timer);
  }, [isGenerating]);

  const generate = useCallback(
    async (request: GenerateSopRequest) => {
      setIsGenerating(true);
      try {
        setResult(await sopApi.generate(request));
        toast.success(TEXT.toast.generated);
      } catch (error) {
        toast.error(errorMessage(error));
      } finally {
        setIsGenerating(false);
      }
    },
    [toast],
  );

  const reset = useCallback(() => setResult(null), []);

  return { result, isGenerating, elapsedSeconds, generate, reset };
}
