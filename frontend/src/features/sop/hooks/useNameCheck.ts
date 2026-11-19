import { useCallback, useState } from 'react';
import { savedSopApi } from '../../../shared/api/savedSopApi';
import { TEXT } from '../../../shared/config/constants';
import { FORM_CONFIG } from '../../../shared/config/form.config';
import { errorMessage } from '../../../shared/lib/errors';
import { useToast } from '../../../shared/ui/toast/useToast';
import { sopNameKey } from '../model/sopName';

/** unchecked: not checked since the last change. available / taken: the result for the current name. */
export type NameCheckStatus = 'empty' | 'unchecked' | 'checking' | 'available' | 'taken';

interface Options {
  /** The SOP being renamed: its own current name counts as available. */
  exceptId?: string;
  /** A name already known to be the user's own (the saved name): counts as checked. */
  knownName?: string;
}

/**
 * The "Check" button of an SOP name field. Any change to the name needs a new check; the result
 * is shown as a toast. The server checks again when saving, so this is guidance, not the guard.
 */
export function useNameCheck(name: string, { exceptId, knownName }: Options = {}) {
  const toast = useToast();
  const [checked, setChecked] = useState<{ key: string; available: boolean } | null>(null);
  const [checkingKey, setCheckingKey] = useState<string | null>(null);
  const key = sopNameKey(name);

  let status: NameCheckStatus;
  if (key === '') {
    status = 'empty';
  } else if (checkingKey === key) {
    status = 'checking';
  } else if (checked?.key === key) {
    status = checked.available ? 'available' : 'taken';
  } else if (knownName !== undefined && sopNameKey(knownName) === key) {
    status = 'available';
  } else {
    status = 'unchecked';
  }

  const check = useCallback(async (): Promise<boolean> => {
    if (key === '') {
      return false;
    }
    if (name.trim().length > FORM_CONFIG.sopNameMaxLength) {
      toast.error(TEXT.nameCheck.tooLong(FORM_CONFIG.sopNameMaxLength));
      return false;
    }
    setCheckingKey(key);
    try {
      const available = await savedSopApi.isNameAvailable(name.trim(), exceptId);
      setChecked({ key, available });
      if (available) {
        toast.success(TEXT.nameCheck.available);
      } else {
        toast.error(TEXT.nameCheck.taken);
      }
      return available;
    } catch (error) {
      toast.error(errorMessage(error));
      return false;
    } finally {
      setCheckingKey(null);
    }
  }, [key, name, exceptId, toast]);

  return { status, check, isAvailable: status === 'available' };
}
