import { useEffect, useState } from 'react';
import { Tooltip } from '../feedback/tooltip/Tooltip';
import type { TooltipPlacement } from '../feedback/tooltip/useTooltip';

interface TruncatedTextProps {
  text: string;
  /** Lines shown before the text is cut with "…". */
  lines?: number;
  placement?: TooltipPlacement;
  className?: string;
}

/**
 * Text cut with "…" after `lines` lines. Only when it is actually cut, hovering shows the full
 * text in a tooltip. Re-measures when the size changes (e.g. the window is resized).
 */
export function TruncatedText({ text, lines = 1, placement = 'top', className = '' }: TruncatedTextProps) {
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
    <Tooltip text={text} enabled={truncated} placement={placement} interactive={false}>
      <span
        ref={setElement}
        className={`truncated-text ${lines > 1 ? 'truncated-text--lines' : ''} ${className}`}
        style={lines > 1 ? { WebkitLineClamp: lines, lineClamp: lines } : undefined}
      >
        {text}
      </span>
    </Tooltip>
  );
}
