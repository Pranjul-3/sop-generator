import type { ReactNode } from 'react';
import { Tooltip } from './tooltip/Tooltip';

export type ChipTone = 'neutral' | 'brand' | 'success' | 'warning' | 'danger' | 'info';

interface StatusChipProps {
  /** Read-only label such as a role or status (default). */
  variant?: 'status';
  tone?: ChipTone;
  tooltip?: string;
  children: ReactNode;
}

interface SuggestionChipProps {
  /** Clickable chip, e.g. a suggested value. */
  variant: 'suggestion';
  onClick: () => void;
  selected?: boolean;
  disabled?: boolean;
  children: ReactNode;
}

export type ChipProps = StatusChipProps | SuggestionChipProps;

/**
 * One chip component with two variants:
 * - status: small uppercase coloured label (role, status), optional tooltip
 * - suggestion: rounded clickable chip that can be selected
 */
export function Chip(props: ChipProps) {
  if (props.variant === 'suggestion') {
    const { onClick, selected = false, disabled, children } = props;
    return (
      <button
        type="button"
        className={`chip chip--suggestion ${selected ? 'chip--selected' : ''}`}
        aria-pressed={selected}
        disabled={disabled}
        onClick={onClick}
      >
        {children}
      </button>
    );
  }
  const { tone = 'neutral', tooltip, children } = props;
  const chip = <span className={`chip chip--status chip--${tone}`}>{children}</span>;
  return tooltip ? <Tooltip text={tooltip}>{chip}</Tooltip> : chip;
}
