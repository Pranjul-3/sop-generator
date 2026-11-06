import { useId, type CSSProperties, type ReactNode } from 'react';
import { createPortal } from 'react-dom';
import { floatingStyle } from '../../../hooks/useFloatingPosition';
import { useTooltip, type TooltipPlacement } from './useTooltip';

interface TooltipProps {
  text: string;
  placement?: TooltipPlacement;
  /**
   * Trigger is focusable and click pins the tooltip open (default). Set false when the child is
   * itself a button with its own action (e.g. IconButton): hover/focus only, no extra tab stop.
   */
  interactive?: boolean;
  /** Smaller single-line bubble for short labels (e.g. icon names). */
  compact?: boolean;
  /** When false, renders only the children (no tooltip). */
  enabled?: boolean;
  children: ReactNode;
}

/** Light tooltip: shows on hover/focus; click pins it until the user clicks elsewhere. Rendered in a portal. */
export function Tooltip({ text, placement = 'top', interactive = true, compact = false, enabled = true, children }: TooltipProps) {
  const id = useId();
  const { anchorRef, bubbleRef, open, pinned, position, handlers } = useTooltip(placement, interactive);

  const bubbleStyle = floatingStyle(position) as CSSProperties;

  if (!enabled) {
    return <>{children}</>;
  }

  return (
    <span
      ref={anchorRef}
      className={`tooltip-anchor ${interactive ? 'tooltip-anchor--interactive' : ''}`}
      tabIndex={interactive ? 0 : undefined}
      role={interactive ? 'button' : undefined}
      aria-expanded={interactive ? pinned : undefined}
      aria-describedby={open ? id : undefined}
      onMouseEnter={handlers.onMouseEnter}
      onMouseLeave={handlers.onMouseLeave}
      onFocus={handlers.onFocus}
      onBlur={handlers.onBlur}
      onClick={interactive ? handlers.onClick : undefined}
      onKeyDown={interactive ? handlers.onKeyDown : undefined}
    >
      {children}
      {open &&
        createPortal(
          <span
            ref={bubbleRef}
            id={id}
            role="tooltip"
            className={`tooltip-bubble ${pinned ? 'tooltip-bubble--pinned' : ''} ${compact ? 'tooltip-bubble--compact' : ''}`}
            data-side={position?.side ?? placement}
            style={bubbleStyle}
          >
            {text}
          </span>,
          document.body,
        )}
    </span>
  );
}
