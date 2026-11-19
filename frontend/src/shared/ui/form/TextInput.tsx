import { useId, useState, type InputHTMLAttributes } from 'react';
import { Eye, EyeOff, type LucideIcon } from 'lucide-react';
import { TEXT } from '../../config/constants';
import { IconButton } from '../button/IconButton';
import type { LabelPosition } from '../../config/form.config';
import { INPUT_RULES, sanitizeInput, type InputRule } from '../../lib/inputRules';
import { useToast } from '../toast/useToast';
import { useReadOnly } from './ReadOnlyContext';
import { FieldShell, describedBy } from './FieldShell';

export type TextInputType = 'text' | 'email' | 'password' | 'date' | 'url' | 'tel';

export interface TextInputProps
  extends Omit<InputHTMLAttributes<HTMLInputElement>, 'type' | 'value' | 'onChange' | 'id' | 'size'> {
  label: string;
  value: string;
  onChange: (value: string) => void;
  type?: TextInputType;
  hint?: string;
  error?: string;
  /** Help shown in an "i" tooltip inside the field. */
  tooltip?: string;
  leadingIcon?: LucideIcon;
  /** Shows "count / maxLength" under the field (needs maxLength). */
  showCount?: boolean;
  /** 'border' (default), 'top' or 'hidden'. */
  labelPosition?: LabelPosition;
  /** Restrict which characters can be typed or pasted (see shared/lib/inputRules). */
  allow?: InputRule;
  /** Icon buttons inside the field (e.g. "suggest with AI"); each label shows as a tooltip on hover. */
  actions?: readonly FieldAction[];
}

export interface FieldAction {
  icon: LucideIcon;
  /** Unique within the field. */
  key: string;
  /** Accessible name and hover tooltip. */
  label: string;
  onClick: () => void;
  loading?: boolean;
  disabled?: boolean;
}

/** Outlined single-line input (label in the border). With type="password" it adds a show/hide toggle. */
export function TextInput({
  label,
  value,
  onChange,
  type = 'text',
  hint,
  error,
  tooltip,
  leadingIcon: LeadingIcon,
  showCount = false,
  labelPosition,
  allow,
  actions = [],
  required,
  maxLength,
  disabled,
  className = '',
  ...rest
}: TextInputProps) {
  const id = useId();
  const readOnly = useReadOnly();
  const [revealed, setRevealed] = useState(false);
  const toast = useToast();

  /** Blocks disallowed characters and over-long input, explaining why in a toast. */
  const handleChange = (raw: string) => {
    const { value: cleaned, rejected } = sanitizeInput(raw, allow, maxLength);
    if (rejected === 'rule' && allow) {
      toast.error(INPUT_RULES[allow].message(label));
    } else if (rejected === 'maxLength' && maxLength !== undefined) {
      toast.error(TEXT.inputRules.maxLength(label, maxLength));
    }
    onChange(cleaned);
  };
  const shownError = error;
  const isPassword = type === 'password';
  const meta = showCount && maxLength ? TEXT.ui.characterCount(value.length, maxLength) : undefined;

  const actionButtons = readOnly
    ? null
    : actions.map((action) => (
        <IconButton
          key={action.key}
          icon={action.icon}
          label={action.label}
          size="sm"
          showTooltip
          className="field-box__action"
          loading={action.loading}
          disabled={disabled || action.disabled}
          onClick={action.onClick}
        />
      ));

  const passwordToggle = isPassword ? (
    <button
      type="button"
      className="field-box__toggle"
      aria-label={revealed ? TEXT.ui.hidePassword : TEXT.ui.showPassword}
      aria-pressed={revealed}
      onClick={() => setRevealed((r) => !r)}
    >
      {revealed ? <EyeOff size={16} /> : <Eye size={16} />}
    </button>
  ) : undefined;

  return (
    <FieldShell
      id={id}
      label={label}
      required={required}
      hint={hint}
      error={shownError}
      tooltip={tooltip}
      meta={meta}
      labelPosition={labelPosition}
      disabled={disabled}
      trailing={
        <>
          {actionButtons}
          {passwordToggle}
        </>
      }
    >
      {LeadingIcon && <LeadingIcon size={16} className="field-box__icon" aria-hidden="true" />}
      <input
        id={id}
        className={`field-control ${className}`.trim()}
        type={isPassword && revealed ? 'text' : type}
        value={value}
        required={required}
        disabled={disabled}
        inputMode={allow ? INPUT_RULES[allow].inputMode : undefined}
        aria-invalid={shownError ? true : undefined}
        aria-describedby={describedBy(id, hint, shownError)}
        onChange={(e) => handleChange(e.target.value)}
        {...rest}
        readOnly={readOnly || rest.readOnly}
      />
    </FieldShell>
  );
}
