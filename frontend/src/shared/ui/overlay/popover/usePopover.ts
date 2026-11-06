import { useMemo, useRef, type CSSProperties, type RefObject } from 'react';
import { FLOATING_CONFIG } from '../../../config/floating.config';
import { useDisclosure } from '../../../hooks/useDisclosure';
import { floatingStyle, useFloatingPosition, type FloatingAlign } from '../../../hooks/useFloatingPosition';
import { useOutsideClick } from '../../../hooks/useOutsideClick';

interface PopoverOptions {
  /** Element the popover is placed against (and that counts as "inside" for outside clicks). */
  anchorRef: RefObject<HTMLElement | null>;
  align?: 'start' | 'end';
  /** Pin to the window corner on the aligned side (e.g. the account menu). */
  pinToViewportEdge?: boolean;
  /** Make the popover at least as wide as the anchor (e.g. a select's options). */
  matchAnchorWidth?: boolean;
  /** Space between the anchor and the popover (px). */
  gap?: number;
}

/**
 * Shared behaviour for floating lists (menus, selects): open state, outside click to close,
 * and fixed positioning below the anchor (rendered in a portal, flips up when needed).
 */
export function usePopover({ anchorRef, align = 'start', pinToViewportEdge = false, matchAnchorWidth = false, gap = FLOATING_CONFIG.menuGap }: PopoverOptions) {
  const floatingRef = useRef<HTMLDivElement>(null);
  const disclosure = useDisclosure();
  const refs = useMemo(() => [anchorRef, floatingRef], [anchorRef]);
  useOutsideClick(refs, disclosure.isOpen, disclosure.close);

  const floatingAlign: FloatingAlign = pinToViewportEdge ? (align === 'end' ? 'viewport-end' : 'viewport-start') : align;
  const position = useFloatingPosition(anchorRef, floatingRef, disclosure.isOpen, {
    side: 'bottom',
    align: floatingAlign,
    gap,
    margin: pinToViewportEdge ? FLOATING_CONFIG.cornerMargin : FLOATING_CONFIG.viewportMargin,
  });

  const style: CSSProperties = {
    ...(floatingStyle(position) as CSSProperties),
    ...(matchAnchorWidth && anchorRef.current ? { minWidth: anchorRef.current.offsetWidth } : {}),
  };

  return { ...disclosure, floatingRef, style };
}
