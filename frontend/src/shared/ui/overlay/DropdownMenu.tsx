import { useCallback, useId, useMemo, useRef, useState, type KeyboardEvent, type ReactNode } from 'react';
import type { LucideIcon } from 'lucide-react';
import { OptionList, type OptionListItem } from './popover/OptionList';
import { useListNavigation } from './popover/useListNavigation';
import { usePopover } from './popover/usePopover';

export interface DropdownMenuItem {
  label: string;
  description?: string;
  icon?: LucideIcon;
  onSelect: () => void;
  tone?: 'default' | 'danger';
}

interface TriggerProps {
  onClick: () => void;
  onKeyDown: (event: KeyboardEvent) => void;
  'aria-expanded': boolean;
  'aria-haspopup': 'menu';
  'aria-controls': string;
}

interface DropdownMenuProps {
  /** Renders the trigger; spread `buttonProps` on a <button>. */
  trigger: (state: { isOpen: boolean; buttonProps: TriggerProps }) => ReactNode;
  items: readonly DropdownMenuItem[];
  /** Optional content above the items (e.g. account details). */
  header?: ReactNode;
  align?: 'start' | 'end';
  /** Pin the menu to the window corner on the aligned side (e.g. the account menu). */
  pinToViewportEdge?: boolean;
  /** Space between the trigger and the menu (px). */
  gap?: number;
}

/** Action menu (role "menu") built on the shared popover + OptionList. */
export function DropdownMenu({ trigger, items, header, align = 'end', pinToViewportEdge = false, gap }: DropdownMenuProps) {
  const id = useId();
  const anchorRef = useRef<HTMLDivElement>(null);
  const popover = usePopover({ anchorRef, align, pinToViewportEdge, gap });
  const labels = useMemo(() => items.map((item) => item.label), [items]);
  /** Highlight the first item only when the menu was opened from the keyboard. */
  const [openedByKeyboard, setOpenedByKeyboard] = useState(false);

  const focusTrigger = useCallback(() => anchorRef.current?.querySelector<HTMLElement>('button')?.focus(), []);
  const close = useCallback(() => {
    popover.close();
    focusTrigger();
  }, [popover, focusTrigger]);
  const select = useCallback(
    (index: number) => {
      const item = items[index];
      close();
      item?.onSelect();
    },
    [items, close],
  );
  const nav = useListNavigation({ isOpen: popover.isOpen, labels, initialIndex: openedByKeyboard ? 0 : -1, onSelect: select, onClose: close });

  const optionItems: OptionListItem[] = items.map((item, index) => ({
    key: `${index}-${item.label}`,
    label: item.label,
    description: item.description,
    icon: item.icon,
    tone: item.tone,
  }));

  const buttonProps: TriggerProps = {
    onClick: () => {
      setOpenedByKeyboard(false);
      popover.toggle();
    },
    onKeyDown: (event) => {
      if (!popover.isOpen && ['ArrowDown', 'Enter', ' '].includes(event.key)) {
        event.preventDefault();
        setOpenedByKeyboard(true);
        popover.open();
      }
    },
    'aria-expanded': popover.isOpen,
    'aria-haspopup': 'menu',
    'aria-controls': `${id}-list`,
  };

  return (
    <div className="dropdown" ref={anchorRef}>
      {trigger({ isOpen: popover.isOpen, buttonProps })}
      {popover.isOpen && (
        <OptionList
          id={`${id}-list`}
          role="menu"
          items={optionItems}
          activeIndex={nav.activeIndex}
          onActiveChange={nav.setActiveIndex}
          onSelect={select}
          onKeyDown={nav.onKeyDown}
          floatingRef={popover.floatingRef}
          style={popover.style}
          header={header}
        />
      )}
    </div>
  );
}
