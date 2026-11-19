import { useCallback, useId, useMemo, useRef, useState } from 'react';
import { ChevronDown, type LucideIcon } from 'lucide-react';
import { TEXT } from '../../config/constants';
import type { LabelPosition } from '../../config/form.config';
import { OptionList } from '../overlay/popover/OptionList';
import { useListNavigation } from '../overlay/popover/useListNavigation';
import { usePopover } from '../overlay/popover/usePopover';
import { useReadOnly } from './ReadOnlyContext';
import { FieldShell, describedBy } from './FieldShell';

export interface SelectOption<V extends string> {
  value: V;
  label: string;
  /** Short explanation shown under the label in the list. */
  description?: string;
  icon?: LucideIcon;
  /** Extra class for the icon, e.g. to colour it. */
  iconClassName?: string;
  /** Listed but cannot be chosen (explain why in `description`). */
  disabled?: boolean;
}

export interface SelectProps<V extends string> {
  label: string;
  value: V | '';
  onChange: (value: V) => void;
  options: readonly SelectOption<V>[];
  placeholder?: string;
  hint?: string;
  error?: string;
  tooltip?: string;
  labelPosition?: LabelPosition;
  required?: boolean;
  disabled?: boolean;
}

/**
 * Outlined dropdown field (same label/tooltip/error behaviour as TextInput). The options open
 * in the shared OptionList, so they look like every other menu in the app.
 */
export function Select<V extends string>({
  label,
  value,
  onChange,
  options,
  placeholder = TEXT.ui.selectPlaceholder,
  hint,
  error,
  tooltip,
  labelPosition,
  required,
  disabled,
}: SelectProps<V>) {
  const readOnly = useReadOnly();
  const id = useId();
  const boxRef = useRef<HTMLDivElement>(null);
  const triggerRef = useRef<HTMLButtonElement>(null);
  const popover = usePopover({ anchorRef: boxRef, align: 'start', matchAnchorWidth: true });
  const labels = useMemo(() => options.map((option) => option.label), [options]);
  const selectedIndex = options.findIndex((option) => option.value === value);
  const selected = options[selectedIndex];
  /** Highlight the current option only when the list was opened from the keyboard. */
  const [openedByKeyboard, setOpenedByKeyboard] = useState(false);

  const close = useCallback(() => {
    popover.close();
    triggerRef.current?.focus();
  }, [popover]);
  const choose = useCallback(
    (index: number) => {
      const option = options[index];
      if (option?.disabled) {
        return;
      }
      if (option) {
        onChange(option.value);
      }
      close();
    },
    [options, onChange, close],
  );
  const nav = useListNavigation({
    isOpen: popover.isOpen,
    labels,
    initialIndex: openedByKeyboard ? Math.max(0, selectedIndex) : -1,
    onSelect: choose,
    onClose: close,
  });

  return (
    <FieldShell
      id={id}
      label={label}
      required={required}
      hint={hint}
      error={error}
      tooltip={tooltip}
      labelPosition={labelPosition}
      disabled={disabled}
      boxRef={boxRef}
      trailing={
        <ChevronDown
          size={16}
          className={`field-box__chevron ${popover.isOpen ? 'field-box__chevron--open' : ''}`}
          aria-hidden="true"
        />
      }
    >
      <button
        ref={triggerRef}
        id={id}
        type="button"
        className={`field-control field-control--select ${selected ? '' : 'field-control--placeholder'}`}
        disabled={disabled || readOnly}
        aria-haspopup="listbox"
        aria-expanded={popover.isOpen}
        aria-controls={`${id}-list`}
        aria-invalid={error ? true : undefined}
        aria-describedby={describedBy(id, hint, error)}
        onClick={() => {
          setOpenedByKeyboard(false);
          popover.toggle();
        }}
        onKeyDown={(event) => {
          if (!popover.isOpen && ['ArrowDown', 'ArrowUp', 'Enter', ' '].includes(event.key)) {
            event.preventDefault();
            setOpenedByKeyboard(true);
            popover.open();
          }
        }}
      >
        {selected?.icon && <selected.icon size={15} className={`field-control__icon ${selected.iconClassName ?? ''}`} aria-hidden="true" />}
        <span className="field-control__value">{selected ? selected.label : placeholder}</span>
      </button>
      {popover.isOpen && (
        <OptionList
          id={`${id}-list`}
          role="listbox"
          labelledBy={id}
          items={options.map((option) => ({
            key: option.value,
            label: option.label,
            description: option.description,
            icon: option.icon,
            iconClassName: option.iconClassName,
            selected: option.value === value,
            disabled: option.disabled,
          }))}
          activeIndex={nav.activeIndex}
          onActiveChange={nav.setActiveIndex}
          onSelect={choose}
          onKeyDown={nav.onKeyDown}
          floatingRef={popover.floatingRef}
          style={popover.style}
        />
      )}
    </FieldShell>
  );
}
