import { useEffect, useRef, type CSSProperties, type KeyboardEvent, type ReactNode, type RefObject } from 'react';
import { createPortal } from 'react-dom';
import { Check, type LucideIcon } from 'lucide-react';

export interface OptionListItem {
  /** Unique within the list. */
  key: string;
  label: string;
  description?: string;
  icon?: LucideIcon;
  /** Extra class for the icon, e.g. to colour it. */
  iconClassName?: string;
  tone?: 'default' | 'danger';
  /** Shows a check mark (selects). */
  selected?: boolean;
  /** Shown greyed out and cannot be chosen. */
  disabled?: boolean;
}

interface OptionListProps {
  id: string;
  /** "menu" for actions, "listbox" for choosing a value. */
  role: 'menu' | 'listbox';
  items: readonly OptionListItem[];
  activeIndex: number;
  onActiveChange: (index: number) => void;
  onSelect: (index: number) => void;
  onKeyDown: (event: KeyboardEvent) => void;
  floatingRef: RefObject<HTMLDivElement | null>;
  style: CSSProperties;
  /** Optional content above the items (e.g. account details). */
  header?: ReactNode;
  labelledBy?: string;
}

/**
 * The floating card shared by DropdownMenu and Select: icon, label, description,
 * keyboard-highlighted item, and a check mark on the selected one. Rendered in a portal.
 */
export function OptionList({
  id,
  role,
  items,
  activeIndex,
  onActiveChange,
  onSelect,
  onKeyDown,
  floatingRef,
  style,
  header,
  labelledBy,
}: OptionListProps) {
  const listRef = useRef<HTMLDivElement>(null);
  const itemRole = role === 'menu' ? 'menuitem' : 'option';
  const itemId = (index: number) => `${id}-item-${index}`;

  // Focus the list when it opens so the keyboard works immediately.
  useEffect(() => {
    listRef.current?.focus({ preventScroll: true });
  }, []);

  // Keep the keyboard-active item in view.
  useEffect(() => {
    if (activeIndex >= 0) {
      document.getElementById(itemId(activeIndex))?.scrollIntoView({ block: 'nearest' });
    }
  });

  return createPortal(
    <div ref={floatingRef} className="option-list" style={style}>
      {header && <div className="option-list__header">{header}</div>}
      <div
        ref={listRef}
        id={id}
        role={role}
        tabIndex={-1}
        aria-labelledby={labelledBy}
        aria-activedescendant={activeIndex >= 0 ? itemId(activeIndex) : undefined}
        className="option-list__items"
        onKeyDown={onKeyDown}
        onMouseLeave={() => onActiveChange(-1)}
      >
        {items.map(({ key, label, description, icon: Icon, iconClassName, tone = 'default', selected, disabled }, index) => (
          <div
            key={key}
            id={itemId(index)}
            role={itemRole}
            aria-selected={role === 'listbox' ? Boolean(selected) : undefined}
            aria-disabled={disabled || undefined}
            className={[
              'option-list__item',
              `option-list__item--${tone}`,
              index === activeIndex ? 'option-list__item--active' : '',
              selected ? 'option-list__item--selected' : '',
              disabled ? 'option-list__item--disabled' : '',
            ]
              .filter(Boolean)
              .join(' ')}
            onMouseEnter={() => onActiveChange(index)}
            onMouseDown={(event) => event.preventDefault()}
            onClick={() => !disabled && onSelect(index)}
          >
            {Icon && <Icon size={16} className={`option-list__icon ${iconClassName ?? ''}`} aria-hidden="true" />}
            <span className="option-list__text">
              <span className="option-list__label">{label}</span>
              {description && <span className="option-list__description">{description}</span>}
            </span>
            {role === 'listbox' && (
              <Check size={15} className="option-list__check" aria-hidden="true" style={{ visibility: selected ? 'visible' : 'hidden' }} />
            )}
          </div>
        ))}
      </div>
    </div>,
    document.body,
  );
}
