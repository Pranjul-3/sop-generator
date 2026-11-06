import { useEffect, useState, type RefObject } from 'react';

const isScrollable = (element: HTMLElement): boolean => {
  const { overflowY } = getComputedStyle(element);
  return (overflowY === 'auto' || overflowY === 'scroll') && element.scrollHeight > element.clientHeight;
};

/** The element itself if it scrolls, otherwise its nearest scrolling ancestor (e.g. on stacked mobile layouts). */
const scrollRootOf = (element: HTMLElement): HTMLElement => {
  let current: HTMLElement | null = element;
  while (current) {
    if (isScrollable(current)) {
      return current;
    }
    current = current.parentElement;
  }
  return element;
};

/**
 * Returns the id of the section currently at the top of a scroll container (for "you are here"
 * highlighting in an outline). If the container does not scroll itself, its nearest scrolling
 * ancestor is watched instead.
 */
export function useScrollSpy(ids: readonly string[], containerRef: RefObject<HTMLElement | null>): string | null {
  const [activeId, setActiveId] = useState<string | null>(ids[0] ?? null);

  useEffect(() => {
    const element = containerRef.current;
    if (!element) {
      return undefined;
    }
    let root = scrollRootOf(element);
    const update = () => {
      const top = root.getBoundingClientRect().top;
      let current: string | null = ids[0] ?? null;
      for (const id of ids) {
        const section = document.getElementById(id);
        if (section && section.getBoundingClientRect().top - top <= 24) {
          current = id;
        }
      }
      // At the very bottom, the last section is the one being read.
      if (root.scrollTop + root.clientHeight >= root.scrollHeight - 4) {
        current = ids[ids.length - 1] ?? current;
      }
      setActiveId(current);
    };
    const onResize = () => {
      const next = scrollRootOf(element);
      if (next !== root) {
        root.removeEventListener('scroll', update);
        root = next;
        root.addEventListener('scroll', update, { passive: true });
      }
      update();
    };
    update();
    root.addEventListener('scroll', update, { passive: true });
    window.addEventListener('resize', onResize);
    return () => {
      root.removeEventListener('scroll', update);
      window.removeEventListener('resize', onResize);
    };
  }, [ids, containerRef]);

  return activeId;
}
