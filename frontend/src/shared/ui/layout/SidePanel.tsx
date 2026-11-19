import type { ReactNode } from 'react';
import { X } from 'lucide-react';
import { IconButton } from '../button/IconButton';

interface SidePanelProps {
  /** Optional: leave out when the list row already shows it. */
  title?: ReactNode;
  /** Accessible name of the panel. */
  label: string;
  /** Under the title (e.g. a status chip). */
  subtitle?: ReactNode;
  closeLabel: string;
  onClose: () => void;
  /** Buttons along the bottom. */
  footer?: ReactNode;
  children: ReactNode;
}

/** Details beside a list (use as ListBoard's `aside`): header with close, scrolling body, action footer. */
export function SidePanel({ title, label, subtitle, closeLabel, onClose, footer, children }: SidePanelProps) {
  const close = <IconButton icon={X} label={closeLabel} size="sm" onClick={onClose} />;
  return (
    <section className="side-panel" aria-label={label}>
      {title || subtitle ? (
        <header className="side-panel__head">
          <div className="side-panel__titles">
            {title && <h3 className="side-panel__title">{title}</h3>}
            {subtitle && <div className="side-panel__subtitle">{subtitle}</div>}
          </div>
          {close}
        </header>
      ) : (
        // No header: the close button floats in the top corner, so the content starts at the top.
        <div className="side-panel__close">{close}</div>
      )}
      <div className="side-panel__body">{children}</div>
      {footer && <footer className="side-panel__footer">{footer}</footer>}
    </section>
  );
}

/** A titled group inside a side panel. */
export function SidePanelSection({ title, children }: { title: string; children: ReactNode }) {
  return (
    <section className="side-panel__section">
      <h4 className="side-panel__section-title">{title}</h4>
      {children}
    </section>
  );
}
