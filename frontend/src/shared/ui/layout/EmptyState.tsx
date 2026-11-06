import type { ReactNode } from 'react';
import type { LucideIcon } from 'lucide-react';

interface EmptyStateProps {
  icon: LucideIcon;
  title?: string;
  text: string;
  action?: ReactNode;
}

/** Centered message for empty lists and "nothing found" results. */
export function EmptyState({ icon: Icon, title, text, action }: EmptyStateProps) {
  return (
    <div className="empty-state">
      <span className="empty-state__icon">
        <Icon size={24} aria-hidden="true" />
      </span>
      {title && <h3 className="empty-state__title">{title}</h3>}
      <p className="empty-state__text">{text}</p>
      {action}
    </div>
  );
}
