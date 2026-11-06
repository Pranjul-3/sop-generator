import type { LucideIcon } from 'lucide-react';

export interface PillNavItem<T extends string> {
  value: T;
  label: string;
  icon?: LucideIcon;
}

interface PillNavProps<T extends string> {
  items: readonly PillNavItem<T>[];
  /** The current section; no item is highlighted when it matches none. */
  value: T;
  onChange: (value: T) => void;
  ariaLabel: string;
}

/**
 * Pill-style navigation between sections (pages). Looks like {@link SegmentedControl} but
 * marks the current page with aria-current instead of acting as tabs. Labels hide on very
 * small screens, leaving the icons.
 */
export function PillNav<T extends string>({ items, value, onChange, ariaLabel }: PillNavProps<T>) {
  return (
    <nav className="segmented segmented--nav" aria-label={ariaLabel}>
      {items.map(({ value: itemValue, label, icon: Icon }) => {
        const active = itemValue === value;
        return (
          <button
            key={itemValue}
            type="button"
            className={`segmented__item ${active ? 'segmented__item--active' : ''}`}
            aria-current={active ? 'page' : undefined}
            aria-label={label}
            title={label}
            onClick={() => onChange(itemValue)}
          >
            {Icon && <Icon size={16} strokeWidth={1.75} aria-hidden="true" />}
            <span className="segmented__label">{label}</span>
          </button>
        );
      })}
    </nav>
  );
}
