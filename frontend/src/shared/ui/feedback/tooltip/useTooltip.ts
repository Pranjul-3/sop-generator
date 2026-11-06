import { useCallback, useEffect, useMemo, useRef, useState, type KeyboardEvent as ReactKeyboardEvent } from 'react';
import { TOOLTIP_CONFIG } from '../../../config/tooltip.config';
import { useEscapeKey } from '../../../hooks/useEscapeKey';
import { useFloatingPosition, type FloatingSide } from '../../../hooks/useFloatingPosition';
import { useOutsideClick } from '../../../hooks/useOutsideClick';

export type TooltipPlacement = FloatingSide;

/**
 * Tooltip behaviour.
 * - Hover or keyboard focus shows it while the pointer/focus is there.
 * - Click (or Enter/Space) pins it open until the user clicks elsewhere, presses Escape, or clicks the trigger again.
 * Positioning comes from useFloatingPosition (portal + fixed), so overflow never clips it.
 */
export function useTooltip(preferred: TooltipPlacement, pinOnClick: boolean) {
  const anchorRef = useRef<HTMLSpanElement>(null);
  const bubbleRef = useRef<HTMLSpanElement>(null);
  const showTimer = useRef<number | undefined>(undefined);
  const [hovered, setHovered] = useState(false);
  const [focused, setFocused] = useState(false);
  const [pinned, setPinned] = useState(false);
  const open = hovered || focused || pinned;
  const outsideRefs = useMemo(() => [anchorRef, bubbleRef], []);

  const position = useFloatingPosition(anchorRef, bubbleRef, open, {
    side: preferred,
    align: 'center',
    gap: TOOLTIP_CONFIG.gap,
    margin: TOOLTIP_CONFIG.viewportMargin,
  });

  const closeAll = useCallback(() => {
    window.clearTimeout(showTimer.current);
    setPinned(false);
    setHovered(false);
    setFocused(false);
  }, []);

  useEscapeKey(open, closeAll);
  useOutsideClick(outsideRefs, pinned, closeAll);
  useEffect(() => () => window.clearTimeout(showTimer.current), []);

  const onMouseEnter = useCallback(() => {
    window.clearTimeout(showTimer.current);
    showTimer.current = window.setTimeout(() => setHovered(true), TOOLTIP_CONFIG.showDelayMs);
  }, []);

  const onMouseLeave = useCallback(() => {
    window.clearTimeout(showTimer.current);
    setHovered(false);
  }, []);

  const togglePinned = useCallback(() => {
    if (!pinOnClick) {
      return;
    }
    setPinned((p) => {
      if (p) {
        setHovered(false);
      }
      return !p;
    });
  }, [pinOnClick]);

  const onKeyDown = useCallback(
    (event: ReactKeyboardEvent) => {
      if (event.key === 'Enter' || event.key === ' ') {
        event.preventDefault();
        togglePinned();
      }
    },
    [togglePinned],
  );

  return {
    anchorRef,
    bubbleRef,
    open,
    pinned,
    position,
    handlers: {
      onMouseEnter,
      onMouseLeave,
      onFocus: () => setFocused(true),
      onBlur: () => setFocused(false),
      onClick: togglePinned,
      onKeyDown,
    },
  };
}
