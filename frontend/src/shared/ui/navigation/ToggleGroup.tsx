import type { LucideIcon } from 'lucide-react';

export interface ToggleOption<T extends string> {
  value: T;
  label: string;
  icon?: LucideIcon;
}

interface ToggleGroupProps<T extends string> {
  options: readonly ToggleOption<T>[];
  value: T;
  onChange: (value: T) => void;
  ariaLabel: string;
  disabled?: boolean;
}

/** Pill-style choice of one option (a radio group), e.g. Private / Public. Arrow keys move the choice. */
export function ToggleGroup<T extends string>({ options, value, onChange, ariaLabel, disabled = false }: ToggleGroupProps<T>) {
  return (
    <div className="segmented segmented--toggle" role="radiogroup" aria-label={ariaLabel}>
      {options.map(({ value: optionValue, label, icon: Icon }, index) => {
        const checked = optionValue === value;
        return (
          <button
            key={optionValue}
            type="button"
            role="radio"
            aria-checked={checked}
            tabIndex={checked ? 0 : -1}
            disabled={disabled}
            className={`segmented__item ${checked ? 'segmented__item--active' : ''}`}
            onClick={() => onChange(optionValue)}
            onKeyDown={(event) => {
              const step = event.key === 'ArrowRight' || event.key === 'ArrowDown' ? 1 : event.key === 'ArrowLeft' || event.key === 'ArrowUp' ? -1 : 0;
              const next = options[(index + step + options.length) % options.length];
              if (step !== 0 && next) {
                event.preventDefault();
                onChange(next.value);
                const group = event.currentTarget.parentElement;
                (group?.querySelectorAll<HTMLButtonElement>('[role="radio"]')[options.indexOf(next)])?.focus();
              }
            }}
          >
            {Icon && <Icon size={14} aria-hidden="true" />}
            <span>{label}</span>
          </button>
        );
      })}
    </div>
  );
}
