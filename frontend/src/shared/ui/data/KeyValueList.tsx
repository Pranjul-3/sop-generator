import type { ReactNode } from 'react';

export interface KeyValueItem {
  label: string;
  value: ReactNode;
  /** Monospace, larger value (e.g. passwords, codes). */
  emphasis?: boolean;
}

export function KeyValueList({ items }: { items: readonly KeyValueItem[] }) {
  return (
    <dl className="kv-list">
      {items.map((item) => (
        <div key={item.label} className="kv-list__row">
          <dt>{item.label}</dt>
          <dd className={item.emphasis ? 'kv-list__value--emphasis' : undefined}>{item.value}</dd>
        </div>
      ))}
    </dl>
  );
}
