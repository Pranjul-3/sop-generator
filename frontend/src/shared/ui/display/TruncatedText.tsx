import { useEffect, useState } from 'react';
import { Tooltip } from '../feedback/tooltip/Tooltip';
import type { TooltipPlacement } from '../feedback/tooltip/useTooltip';

interface TruncatedTextProps {
  text: string;
  /** Lines shown before the text is cut with "…". */
  lines?: number;
  /** Also cut after this many characters (with "…"), whatever the space; see TRUNCATE in ui.config. */
  maxChars?: number;
  placement?: TooltipPlacement;
  className?: string;
}

/**
 * Text cut with "…" after `maxChars` characters and/or after `lines` lines (when space runs out).
 * Only when it is actually cut, hovering shows the full text in a tooltip. Re-measures when the
 * size changes (e.g. the window is resized).
 */
export function TruncatedText({ text, lines = 1, maxChars, placement = 'top', className = '' }: TruncatedTextProps) {
  const cutByLength = maxChars !== undefined && text.length > maxChars;
  const shown = cutByLength ? `${text.slice(0, maxChars).trimEnd()}…` : text;
  const [element, setElement] = useState<HTMLSpanElement | null>(null);
  const [truncated, setTruncated] = useState(false);

  useEffect(() => {
    if (!element) {
      return undefined;
    }
    const measure = () =>
      setTruncated(element.scrollHeight > element.clientHeight + 1 || element.scrollWidth > element.clientWidth + 1);
    measure();
    const observer = new ResizeObserver(measure);
    observer.observe(element);
    return () => observer.disconnect();
  }, [element, text]);

  return (
    <Tooltip text={text} enabled={truncated || cutByLength} placement={placement} interactive={false}>
      <span
        ref={setElement}
        className={`truncated-text ${lines > 1 ? 'truncated-text--lines' : ''} ${className}`}
        style={lines > 1 ? { WebkitLineClamp: lines, lineClamp: lines } : undefined}
      >
        {shown}
      </span>
    </Tooltip>
  );
}
