import type { ReactNode, Ref } from 'react';
import { TEXT } from '../../config/constants';
import { FORM_CONFIG, type LabelPosition } from '../../config/form.config';
import { InfoTip } from '../feedback/InfoTip';

export interface FieldShellProps {
  id: string;
  label: string;
  required?: boolean;
  /** Help text below the field. */
  hint?: string;
  /** Marks the field invalid (red). The text is announced to screen readers; forms show it in a toast. */
  error?: string;
  /** Help in an "i" tooltip shown inside the field, on the right. */
  tooltip?: string;
  /** Right-aligned text under the field, e.g. a character counter. */
  meta?: string;
  /** 'border' (in the top border, default), 'top' (above the box) or 'hidden' (screen readers only). */
  labelPosition?: LabelPosition;
  multiline?: boolean;
  size?: 'md' | 'lg';
  disabled?: boolean;
  /** The control (input/textarea). */
  children: ReactNode;
  /** Extra controls inside the box after the tooltip, e.g. the password toggle. */
  trailing?: ReactNode;
  /** Ref to the outlined box (e.g. to anchor a dropdown list to it). */
  boxRef?: Ref<HTMLDivElement>;
}

/**
 * Outlined field: the label sits in the top border, the tooltip icon inside the box,
 * and hint/error/counter below it.
 */
export function FieldShell({
  id,
  label,
  required,
  hint,
  error,
  tooltip,
  meta,
  labelPosition = FORM_CONFIG.defaultLabelPosition,
  multiline = false,
  size = 'md',
  disabled = false,
  children,
  trailing,
  boxRef,
}: FieldShellProps) {
  const boxClass = [
    'field-box',
    multiline ? 'field-box--multiline' : '',
    `field-box--${size}`,
    disabled ? 'field-box--disabled' : '',
  ]
    .filter(Boolean)
    .join(' ');

  const labelContent = (
    <>
      {label}
      {required && (
        <span className="field__required" aria-label={TEXT.ui.required}>
          {' '}*
        </span>
      )}
    </>
  );
  const labelClass =
    labelPosition === 'border' ? 'field-box__label' : labelPosition === 'top' ? 'field__label' : 'sr-only';
  const labelElement = (
    <label className={labelClass} htmlFor={id}>
      {labelContent}
    </label>
  );

  return (
    <div className={`field field--label-${labelPosition} ${error ? 'field--invalid' : ''}`}>
      {labelPosition !== 'border' && labelElement}
      <div className={boxClass} ref={boxRef}>
        {labelPosition === 'border' && labelElement}
        {children}
        {tooltip && (
          <span className="field-box__adornment">
            <InfoTip text={tooltip} />
          </span>
        )}
        {trailing}
      </div>
      {error && (
        <span id={`${id}-message`} className="sr-only" role="alert">
          {error}
        </span>
      )}
      {(hint || meta) && !error && (
        <div className="field__footer">
          {hint && (
            <span id={`${id}-message`} className="field__hint">
              {hint}
            </span>
          )}
          {meta && <span className="field__meta">{meta}</span>}
        </div>
      )}
      {error && meta && (
        <div className="field__footer">
          <span className="field__meta">{meta}</span>
        </div>
      )}
    </div>
  );
}

/** aria-describedby value when the field shows a hint or error. */
export const describedBy = (id: string, hint?: string, error?: string): string | undefined =>
  hint || error ? `${id}-message` : undefined;
