import type { ReactNode } from 'react';
import type { LucideIcon } from 'lucide-react';
import { Logo } from '../display/Logo';
import { Spinner } from '../feedback/Spinner';

interface StatusScreenProps {
  /** Shows a spinner instead of an icon card (loading/redirecting). */
  loading?: boolean;
  icon?: LucideIcon;
  title?: string;
  text: string;
  action?: ReactNode;
}

/** Full-screen state with the logo: loading, no access, errors. */
export function StatusScreen({ loading = false, icon: Icon, title, text, action }: StatusScreenProps) {
  if (loading) {
    return (
      <div className="state">
        <Logo size="lg" />
        <Spinner size={24} label={text} />
        <p className="state__text">{text}</p>
      </div>
    );
  }
  return (
    <div className="state">
      <div className="state__card">
        <Logo size="lg" />
        {Icon && (
          <span className="state__icon">
            <Icon size={28} aria-hidden="true" />
          </span>
        )}
        {title && <h2 className="state__title">{title}</h2>}
        <p className="state__text">{text}</p>
        {action}
      </div>
    </div>
  );
}
