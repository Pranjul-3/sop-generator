import { useCallback, useEffect, useState, type KeyboardEvent } from 'react';

interface ListNavigationOptions {
  isOpen: boolean;
  /** Item labels, in order (used for type-to-jump). */
  labels: readonly string[];
  /** Index to highlight when the list opens; -1 = none (e.g. opened with the mouse). */
  initialIndex?: number;
  onSelect: (index: number) => void;
  onClose: () => void;
}

/**
 * Keyboard support for an open list: Arrow keys, Home/End, Enter/Space to choose,
 * Escape/Tab to close, and typing a letter jumps to the next item starting with it.
 */
export function useListNavigation({ isOpen, labels, initialIndex = -1, onSelect, onClose }: ListNavigationOptions) {
  const [activeIndex, setActiveIndex] = useState(initialIndex);
  const count = labels.length;

  useEffect(() => {
    if (isOpen) {
      setActiveIndex(Math.min(initialIndex, count - 1));
    }
  }, [isOpen, initialIndex, count]);

  const onKeyDown = useCallback(
    (event: KeyboardEvent) => {
      if (count === 0) {
        return;
      }
      switch (event.key) {
        case 'ArrowDown':
          event.preventDefault();
          setActiveIndex((i) => (i < 0 ? 0 : (i + 1) % count));
          break;
        case 'ArrowUp':
          event.preventDefault();
          setActiveIndex((i) => (i < 0 ? count - 1 : (i - 1 + count) % count));
          break;
        case 'Home':
          event.preventDefault();
          setActiveIndex(0);
          break;
        case 'End':
          event.preventDefault();
          setActiveIndex(count - 1);
          break;
        case 'Enter':
        case ' ':
          event.preventDefault();
          if (activeIndex >= 0) {
            onSelect(activeIndex);
          }
          break;
        case 'Escape':
          event.preventDefault();
          event.stopPropagation();
          onClose();
          break;
        case 'Tab':
          onClose();
          break;
        default:
          if (event.key.length === 1 && /\S/.test(event.key)) {
            const key = event.key.toLowerCase();
            for (let step = 1; step <= count; step++) {
              const index = (Math.max(activeIndex, -1) + step) % count;
              if (labels[index]?.toLowerCase().startsWith(key)) {
                setActiveIndex(index);
                break;
              }
            }
          }
      }
    },
    [count, labels, activeIndex, onSelect, onClose],
  );

  return { activeIndex, setActiveIndex, onKeyDown };
}
