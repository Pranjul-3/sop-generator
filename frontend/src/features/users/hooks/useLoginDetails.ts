import { useCallback, useEffect, useState } from 'react';
import { usersApi } from '../../../shared/api/usersApi';
import { errorMessage } from '../../../shared/lib/errors';
import type { LoginDetails, ManagedUser } from '../../../shared/types/users';
import { useToast } from '../../../shared/ui/toast/useToast';
import { TEXT } from '../../../shared/config/constants';

/** Loads a user's sign-in details while `user` is set, and resets their password on request. */
export function useLoginDetails(user: ManagedUser | null, onReset: () => void) {
  const toast = useToast();
  const [details, setDetails] = useState<LoginDetails | null>(null);
  const [isLoading, setIsLoading] = useState(false);
  const [isResetting, setIsResetting] = useState(false);

  useEffect(() => {
    setDetails(null);
    if (!user) {
      return;
    }
    let cancelled = false;
    setIsLoading(true);
    usersApi
      .loginDetails(user.id)
      .then((result) => {
        if (!cancelled) {
          setDetails(result);
        }
      })
      .catch((error: unknown) => {
        if (!cancelled) {
          toast.error(errorMessage(error));
        }
      })
      .finally(() => {
        if (!cancelled) {
          setIsLoading(false);
        }
      });
    return () => {
      cancelled = true;
    };
  }, [user, toast]);

  const resetPassword = useCallback(async () => {
    if (!user) {
      return;
    }
    setIsResetting(true);
    try {
      setDetails(await usersApi.resetPassword(user.id));
      toast.success(TEXT.users.resetDone(user.email));
      onReset();
    } catch (error) {
      toast.error(errorMessage(error));
    } finally {
      setIsResetting(false);
    }
  }, [user, toast, onReset]);

  return { details, isLoading, isResetting, resetPassword };
}
