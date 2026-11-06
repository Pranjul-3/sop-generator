import type { ReactNode } from 'react';

interface ChipGroupProps {
  /** Optional lead-in text, e.g. "Try an example:". */
  label?: string;
  /** Space between items. */
  gap?: 'sm' | 'md';
  children: ReactNode;
}

/** Wrapping row of Chips. */
export function ChipGroup({ label, gap = 'sm', children }: ChipGroupProps) {
  return (
    <div className={`chip-group chip-group--${gap}`}>
      {label && <span className="chip-group__label">{label}</span>}
      {children}
    </div>
  );
}
