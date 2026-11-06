import type { ReactNode } from 'react';
import type { LucideIcon } from 'lucide-react';

export interface SegmentedItem<T extends string> {
  value: T;
  label: string;
  icon?: LucideIcon;
  /** Small trailing badge, e.g. a count or a status icon. */
  badge?: ReactNode;
}

interface SegmentedControlProps<T extends string> {
  items: readonly SegmentedItem<T>[];
  value: T;
  onChange: (value: T) => void;
  ariaLabel: string;
  /** DOM id prefix linking tabs to their panels (`${idPrefix}-panel-${value}`). */
  idPrefix: string;
}

/** Pill-style tabs: one option active at a time. */
export function SegmentedControl<T extends string>({ items, value, onChange, ariaLabel, idPrefix }: SegmentedControlProps<T>) {
  return (
    <div className="segmented" role="tablist" aria-label={ariaLabel}>
      {items.map(({ value: itemValue, label, icon: Icon, badge }) => {
        const active = itemValue === value;
        return (
          <button
            key={itemValue}
            type="button"
            role="tab"
            id={`${idPrefix}-tab-${itemValue}`}
            aria-selected={active}
            aria-controls={`${idPrefix}-panel-${itemValue}`}
            tabIndex={active ? 0 : -1}
            className={`segmented__item ${active ? 'segmented__item--active' : ''}`}
            onClick={() => onChange(itemValue)}
            onKeyDown={(event) => {
              const index = items.findIndex((item) => item.value === value);
              const step = event.key === 'ArrowRight' ? 1 : event.key === 'ArrowLeft' ? -1 : 0;
              const next = items[(index + step + items.length) % items.length];
              if (step !== 0 && next) {
                event.preventDefault();
                onChange(next.value);
                document.getElementById(`${idPrefix}-tab-${next.value}`)?.focus();
              }
            }}
          >
            {Icon && <Icon size={14} aria-hidden="true" />}
            <span>{label}</span>
            {badge !== undefined && <span className="segmented__badge">{badge}</span>}
          </button>
        );
      })}
    </div>
  );
}
