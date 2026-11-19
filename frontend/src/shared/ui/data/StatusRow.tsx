import type { ComponentPropsWithoutRef } from 'react';
import type { ChipTone } from '../feedback/Chip';

interface StatusRowProps extends ComponentPropsWithoutRef<'li'> {
  /** Colours the bar on the left edge (a Chip tone). */
  tone: ChipTone;
  /** Its details are open. */
  selected?: boolean;
}

/** One line of a list (an <li>) with a status-coloured bar on the left; the caller lays out the content. */
export function StatusRow({ tone, selected = false, className = '', children, ...rest }: StatusRowProps) {
  return (
    <li {...rest} className={`status-row status-row--${tone} ${selected ? 'status-row--selected' : ''} ${className}`.trim()}>
      {children}
    </li>
  );
}
