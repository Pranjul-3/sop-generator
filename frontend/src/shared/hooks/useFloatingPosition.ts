import { useCallback, useEffect, useLayoutEffect, useState, type RefObject } from 'react';

export type FloatingSide = 'top' | 'bottom' | 'left' | 'right';
/** center/start/end align with the anchor; viewport-start/viewport-end pin to the window edge. */
export type FloatingAlign = 'center' | 'start' | 'end' | 'viewport-start' | 'viewport-end';

export interface FloatingPosition {
  top: number;
  left: number;
  side: FloatingSide;
  /** Horizontal offset of the anchor's centre inside the floating element (arrows on top/bottom). */
  arrowLeft: number;
  /** Vertical offset of the anchor's centre inside the floating element (arrows on left/right). */
  arrowTop: number;
}

interface Options {
  side: FloatingSide;
  align: FloatingAlign;
  /** Space between anchor and floating element. */
  gap: number;
  /** Minimum distance from the window edges. */
  margin: number;
}

const clamp = (value: number, min: number, max: number) => Math.min(Math.max(value, min), Math.max(min, max));

/**
 * Positions a floating element (tooltip, menu) next to its anchor in viewport coordinates.
 * Render the floating element in a portal with `position: fixed`, so containers with overflow
 * cannot clip it. Flips to the other side when there is no room and stays inside the window.
 * Follows scroll, window resize and size changes of the anchor while open.
 */
export function useFloatingPosition(
  anchorRef: RefObject<HTMLElement | null>,
  floatingRef: RefObject<HTMLElement | null>,
  open: boolean,
  { side: preferred, align, gap, margin }: Options,
): FloatingPosition | null {
  const [position, setPosition] = useState<FloatingPosition | null>(null);

  const update = useCallback(() => {
    const anchor = anchorRef.current;
    const floating = floatingRef.current;
    if (!anchor || !floating) {
      return;
    }
    const rect = anchor.getBoundingClientRect();
    const width = floating.offsetWidth;
    const height = floating.offsetHeight;
    const anchorCenterX = rect.left + rect.width / 2;
    const anchorCenterY = rect.top + rect.height / 2;

    if (preferred === 'left' || preferred === 'right') {
      const fitsRight = rect.right + width + gap <= window.innerWidth - margin;
      const fitsLeft = rect.left - width - gap >= margin;
      const side: FloatingSide =
        preferred === 'right' ? (fitsRight || !fitsLeft ? 'right' : 'left') : fitsLeft || !fitsRight ? 'left' : 'right';
      const top = clamp(anchorCenterY - height / 2, margin, window.innerHeight - height - margin);
      setPosition({
        top,
        left: side === 'right' ? rect.right + gap : rect.left - width - gap,
        side,
        arrowLeft: 0,
        arrowTop: clamp(anchorCenterY - top, 10, height - 10),
      });
      return;
    }

    const fitsTop = rect.top - height - gap >= margin;
    const fitsBottom = rect.bottom + height + gap <= window.innerHeight - margin;
    const side: FloatingSide =
      preferred === 'top' ? (fitsTop || !fitsBottom ? 'top' : 'bottom') : fitsBottom || !fitsTop ? 'bottom' : 'top';
    const idealLeft =
      align === 'start'
        ? rect.left
        : align === 'end'
          ? rect.right - width
          : align === 'viewport-start'
            ? margin
            : align === 'viewport-end'
              ? window.innerWidth - width - margin
              : anchorCenterX - width / 2;
    const left = clamp(idealLeft, margin, window.innerWidth - width - margin);
    setPosition({
      top: side === 'top' ? rect.top - height - gap : rect.bottom + gap,
      left,
      side,
      arrowLeft: clamp(anchorCenterX - left, 12, width - 12),
      arrowTop: 0,
    });
  }, [anchorRef, floatingRef, preferred, align, gap, margin]);

  useLayoutEffect(() => {
    if (open) {
      update();
    } else {
      setPosition(null);
    }
  }, [open, update]);

  useEffect(() => {
    if (!open) {
      return undefined;
    }
    window.addEventListener('scroll', update, true);
    window.addEventListener('resize', update);
    // Re-place when the anchor or the floating element changes size (e.g. a sidebar animating closed).
    const observer = new ResizeObserver(update);
    if (anchorRef.current) {
      observer.observe(anchorRef.current);
    }
    if (floatingRef.current) {
      observer.observe(floatingRef.current);
    }
    return () => {
      window.removeEventListener('scroll', update, true);
      window.removeEventListener('resize', update);
      observer.disconnect();
    };
  }, [open, update, anchorRef, floatingRef]);

  return position;
}

/**
 * Style for the floating element: transparent until measured, then placed.
 * (Transparent rather than visibility:hidden, so it can take keyboard focus straight away.)
 */
export function floatingStyle(position: FloatingPosition | null): Record<string, string | number> {
  return position
    ? { top: position.top, left: position.left, '--arrow-left': `${position.arrowLeft}px`, '--arrow-top': `${position.arrowTop}px` }
    : { top: 0, left: 0, opacity: 0, pointerEvents: 'none' };
}
