import type { ReactNode } from 'react';
import type { LucideIcon } from 'lucide-react';

export type PanelTone = 'default' | 'warning' | 'success' | 'danger';

interface PanelProps {
  title?: string;
  icon?: LucideIcon;
  /** Right side of the title row (e.g. elapsed time, a link). */
  aside?: ReactNode;
  tone?: PanelTone;
  children: ReactNode;
}

/** Bordered white box with an optional title row. */
export function Panel({ title, icon: Icon, aside, tone = 'default', children }: PanelProps) {
  return (
    <section className={`panel panel--${tone}`}>
      {(title || aside) && (
        <div className="panel__head">
          {title && (
            <h3 className="panel__title">
              {Icon && <Icon size={16} aria-hidden="true" />} {title}
            </h3>
          )}
          {aside && <div className="panel__aside">{aside}</div>}
        </div>
      )}
      {children}
    </section>
  );
}
