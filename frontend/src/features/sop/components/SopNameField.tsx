import { SearchCheck } from 'lucide-react';
import { TEXT } from '../../../shared/config/constants';
import { FORM_CONFIG } from '../../../shared/config/form.config';
import { TextInput, type FieldAction } from '../../../shared/ui';
import type { NameCheckStatus } from '../hooks/useNameCheck';

interface Props {
  label: string;
  value: string;
  onChange: (value: string) => void;
  status: NameCheckStatus;
  onCheck: () => void;
  /** Extra buttons inside the field, before Check (e.g. "suggest with AI"). */
  actions?: readonly FieldAction[];
  /** Shown while the name is not checked yet. */
  uncheckedHint?: string;
  /** Overrides the status message (e.g. "Required" after submit). */
  error?: string;
  disabled?: boolean;
}

/** SOP name input with a Check button; the hint or error says whether the current name is free. */
export function SopNameField({ label, value, onChange, status, onCheck, actions = [], uncheckedHint, error, disabled }: Props) {
  const N = TEXT.nameCheck;
  const check: FieldAction = {
    key: 'check',
    icon: SearchCheck,
    label: N.check,
    loading: status === 'checking',
    disabled: status === 'empty' || status === 'available',
    onClick: onCheck,
  };
  const shownError = error ?? (status === 'taken' ? N.taken : undefined);
  const hint = status === 'unchecked' ? (uncheckedHint ?? N.unchecked) : undefined;
  return (
    <TextInput
      label={label}
      allow="text"
      maxLength={FORM_CONFIG.sopNameMaxLength}
      value={value}
      onChange={onChange}
      error={shownError}
      hint={hint}
      required
      disabled={disabled}
      actions={[...actions, check]}
    />
  );
}
