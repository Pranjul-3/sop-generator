import { useCallback, useId, useState } from 'react';

/** Open/closed state for one accordion section, plus the ids that link header and body. */
export function useAccordion(defaultOpen: boolean) {
  const [open, setOpen] = useState(defaultOpen);
  const bodyId = useId();
  const toggle = useCallback(() => setOpen((o) => !o), []);
  return { open, toggle, bodyId };
}

const TOGGLE_SELECTOR = '.accordion__toggle';

/** Opens (if closed) and scrolls to an accordion section by its DOM id. */
export function revealAccordion(id: string): void {
  const section = document.getElementById(id);
  const toggle = section?.querySelector<HTMLButtonElement>(TOGGLE_SELECTOR);
  if (toggle?.getAttribute('aria-expanded') === 'false') {
    toggle.click();
  }
  section?.scrollIntoView({ behavior: 'smooth', block: 'start' });
}
