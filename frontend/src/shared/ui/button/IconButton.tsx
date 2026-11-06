import type { ButtonHTMLAttributes } from 'react';
import type { LucideIcon } from 'lucide-react';
import { Spinner } from '../feedback/Spinner';
import { Tooltip } from '../feedback/tooltip/Tooltip';

export interface IconButtonProps extends Omit<ButtonHTMLAttributes<HTMLButtonElement>, 'children' | 'aria-label'> {
  icon: LucideIcon;
  /** Accessible name; also shown as a tooltip when showTooltip is true. */
  label: string;
  variant?: 'default' | 'danger';
  size?: 'sm' | 'md';
  loading?: boolean;
  showTooltip?: boolean;
}

export function IconButton({
  icon: Icon,
  label,
  variant = 'default',
  size = 'md',
  loading = false,
  showTooltip = false,
  disabled,
  type = 'button',
  className = '',
  ...rest
}: IconButtonProps) {
  const iconSize = size === 'sm' ? 14 : 17;
  const button = (
    <button
      type={type}
      className={`icon-button icon-button--${variant} icon-button--${size} ${className}`.trim()}
      aria-label={label}
      disabled={disabled || loading}
      {...rest}
    >
      {loading ? <Spinner size={iconSize} /> : <Icon size={iconSize} aria-hidden="true" />}
    </button>
  );
  return showTooltip ? (
    <Tooltip text={label} interactive={false}>
      {button}
    </Tooltip>
  ) : (
    button
  );
}
