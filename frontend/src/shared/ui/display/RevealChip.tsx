import type { ReactNode } from 'react';

interface RevealChipProps {
  /** The round part that is always visible (an avatar or an icon). */
  lead: ReactNode;
  /** Shown when hovered or focused (or always when expanded). Also the accessible name. */
  text: string;
  /** Keep the text always visible. */
  expanded?: boolean;
}

/** A small round chip that slides open to the right on hover or focus to show its text (a name, a date…). */
export function RevealChip({ lead, text, expanded = false }: RevealChipProps) {
  return (
    <span className={`reveal-chip ${expanded ? 'reveal-chip--expanded' : ''}`} tabIndex={expanded ? undefined : 0} aria-label={text}>
      <span className="reveal-chip__lead">{lead}</span>
      <span className="reveal-chip__text" aria-hidden="true">
        {text}
      </span>
    </span>
  );
}
