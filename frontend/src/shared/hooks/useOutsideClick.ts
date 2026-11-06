import { useEffect, type RefObject } from 'react';

/** Calls onOutside when the user presses the pointer outside all the given elements, while enabled. */
export function useOutsideClick(
  refs: ReadonlyArray<RefObject<HTMLElement | null>>,
  enabled: boolean,
  onOutside: () => void,
): void {
  useEffect(() => {
    if (!enabled) {
      return undefined;
    }
    const onPointerDown = (event: PointerEvent) => {
      const target = event.target as Node;
      if (!refs.some((ref) => ref.current?.contains(target))) {
        onOutside();
      }
    };
    document.addEventListener('pointerdown', onPointerDown);
    return () => document.removeEventListener('pointerdown', onPointerDown);
  }, [refs, enabled, onOutside]);
}
