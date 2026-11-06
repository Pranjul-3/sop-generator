import { Fragment } from 'react';
import { ChevronRight, House } from 'lucide-react';

interface BreadcrumbsProps {
  items: readonly string[];
  homeLabel: string;
}

export function Breadcrumbs({ items, homeLabel }: BreadcrumbsProps) {
  return (
    <nav className="breadcrumbs" aria-label="Breadcrumb">
      <House size={14} aria-label={homeLabel} />
      {items.map((item, index) => (
        <Fragment key={item}>
          <ChevronRight size={12} className="breadcrumbs__sep" aria-hidden="true" />
          <span className={index === items.length - 1 ? 'breadcrumbs__item--current' : undefined} aria-current={index === items.length - 1 ? 'page' : undefined}>
            {item}
          </span>
        </Fragment>
      ))}
    </nav>
  );
}
