import { useEffect, useState } from 'react';
import { sopApi } from '../../../shared/api/sopApi';
import { errorMessage } from '../../../shared/lib/errors';
import { useToast } from '../../../shared/ui/toast/useToast';
import type { ReviewSettings } from '../../../shared/types/sop';

/** Loaded once per page load and shared: the limits live in the server's application.yml (`review:`). */
let loading: Promise<ReviewSettings> | null = null;

const load = (): Promise<ReviewSettings> => {
  loading ??= sopApi.reviewSettings().catch((error: unknown) => {
    loading = null; // try again next time
    throw error;
  });
  return loading;
};

/** The approval settings, or null while loading (or if they could not be loaded). */
export function useReviewSettings(): ReviewSettings | null {
  const toast = useToast();
  const [settings, setSettings] = useState<ReviewSettings | null>(null);
  useEffect(() => {
    let active = true;
    load()
      .then((value) => active && setSettings(value))
      .catch((error: unknown) => active && toast.error(errorMessage(error)));
    return () => {
      active = false;
    };
  }, [toast]);
  return settings;
}
