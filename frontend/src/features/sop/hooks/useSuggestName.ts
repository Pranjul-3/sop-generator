import { useCallback, useState } from 'react';
import { sopApi } from '../../../shared/api/sopApi';
import { TEXT } from '../../../shared/config/constants';
import { errorMessage } from '../../../shared/lib/errors';
import { isBlank } from '../../../shared/lib/validators';
import { useToast } from '../../../shared/ui/toast/useToast';

/** Asks the AI for an SOP name based on the task text. */
export function useSuggestName() {
  const toast = useToast();
  const [isSuggesting, setIsSuggesting] = useState(false);

  const suggest = useCallback(
    async (context: string): Promise<string | null> => {
      if (isBlank(context)) {
        toast.error(TEXT.generate.suggestNameNeedsTask);
        return null;
      }
      setIsSuggesting(true);
      try {
        const name = await sopApi.suggestName(context.trim());
        toast.success(TEXT.generate.suggestNameDone);
        return name;
      } catch (error) {
        toast.error(errorMessage(error));
        return null;
      } finally {
        setIsSuggesting(false);
      }
    },
    [toast],
  );

  return { suggest, isSuggesting };
}
