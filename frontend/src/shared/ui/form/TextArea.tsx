import { useId, type TextareaHTMLAttributes } from 'react';
import { TEXT } from '../../config/constants';
import type { LabelPosition } from '../../config/form.config';
import { sanitizeInput } from '../../lib/inputRules';
import { useToast } from '../toast/useToast';
import { useReadOnly } from './ReadOnlyContext';
import { FieldShell, describedBy } from './FieldShell';

export interface TextAreaProps
  extends Omit<TextareaHTMLAttributes<HTMLTextAreaElement>, 'value' | 'onChange' | 'id'> {
  label: string;
  value: string;
  onChange: (value: string) => void;
  hint?: string;
  error?: string;
  /** Help shown in an "i" tooltip inside the field. */
  tooltip?: string;
  showCount?: boolean;
  /** 'border' (default), 'top' or 'hidden'. */
  labelPosition?: LabelPosition;
  size?: 'md' | 'lg';
}

/** Outlined multi-line input (label in the border). */
export function TextArea({
  label,
  value,
  onChange,
  hint,
  error,
  tooltip,
  showCount = false,
  labelPosition,
  required,
  maxLength,
  disabled,
  rows = 3,
  size = 'md',
  className = '',
  ...rest
}: TextAreaProps) {
  const readOnly = useReadOnly();
  const id = useId();
  const toast = useToast();
  const meta = showCount && maxLength ? TEXT.ui.characterCount(value.length, maxLength) : undefined;

  const handleChange = (raw: string) => {
    const { value: cleaned, rejected } = sanitizeInput(raw, undefined, maxLength);
    if (rejected === 'maxLength' && maxLength !== undefined) {
      toast.error(TEXT.inputRules.maxLength(label, maxLength));
    }
    onChange(cleaned);
  };
  return (
    <FieldShell
      id={id}
      label={label}
      required={required}
      hint={hint}
      error={error}
      tooltip={tooltip}
      meta={meta}
      labelPosition={labelPosition}
      multiline
      size={size}
      disabled={disabled}
    >
      <textarea
        id={id}
        className={`field-control ${className}`.trim()}
        rows={rows}
        value={value}
        required={required}
        disabled={disabled}
        aria-invalid={error ? true : undefined}
        aria-describedby={describedBy(id, hint, error)}
        onChange={(e) => handleChange(e.target.value)}
        {...rest}
        readOnly={readOnly || rest.readOnly}
      />
    </FieldShell>
  );
}
