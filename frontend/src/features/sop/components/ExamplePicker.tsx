import { ChevronDown, Lightbulb } from 'lucide-react';
import { TEXT } from '../../../shared/config/constants';
import { DropdownMenu } from '../../../shared/ui';

interface Props {
  onPick: (example: string) => void;
  disabled?: boolean;
}

/** "Use an example" menu: fills the task box with a sample task. */
export function ExamplePicker({ onPick, disabled = false }: Props) {
  return (
    <DropdownMenu
      align="start"
      trigger={({ isOpen, buttonProps }) => (
        <button type="button" className="example-trigger" disabled={disabled} {...buttonProps}>
          <Lightbulb size={15} aria-hidden="true" />
          {TEXT.generate.examplesButton}
          <ChevronDown size={15} className={`example-trigger__chevron ${isOpen ? 'example-trigger__chevron--open' : ''}`} aria-hidden="true" />
        </button>
      )}
      items={TEXT.generate.examples.map((example) => ({ label: example, onSelect: () => onPick(example) }))}
    />
  );
}
