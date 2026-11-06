import type { ButtonHTMLAttributes, ReactNode } from 'react';
import { ChevronDown } from 'lucide-react';

export interface PillButtonProps extends Omit<ButtonHTMLAttributes<HTMLButtonElement>, 'children'> {
  /** Shown before the label, e.g. an avatar or icon. */
  leading?: ReactNode;
  label: string;
  /** Hide the label on small screens, leaving the leading content. */
  collapseLabelOnMobile?: boolean;
  /** Shows a chevron that flips while a menu is open. Leave undefined for no chevron. */
  open?: boolean;
}

/** Rounded outline button, e.g. an account menu trigger: [avatar] Name ⌄ */
export function PillButton({ leading, label, collapseLabelOnMobile = false, open, className = '', type = 'button', ...rest }: PillButtonProps) {
  return (
    <button type={type} className={`pill-button ${className}`} {...rest}>
      {leading}
      <span className={`pill-button__label ${collapseLabelOnMobile ? 'pill-button__label--collapse' : ''}`}>{label}</span>
      {open !== undefined && (
        <ChevronDown size={16} aria-hidden="true" className={`pill-button__chevron ${open ? 'pill-button__chevron--open' : ''}`} />
      )}
    </button>
  );
}
