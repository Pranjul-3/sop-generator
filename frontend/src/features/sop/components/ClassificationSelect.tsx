import { Shield } from 'lucide-react';
import { CLASSIFICATION_ICON_CLASS, isClassificationLevel, type ClassificationLevel } from '../../../shared/config/classification.config';
import { TEXT } from '../../../shared/config/constants';
import { Select, type SelectOption } from '../../../shared/ui';

const OPTIONS: readonly SelectOption<ClassificationLevel>[] = TEXT.classificationLevels.map((level) => ({
  value: level,
  label: level,
  icon: Shield,
  iconClassName: CLASSIFICATION_ICON_CLASS[level],
}));

interface Props {
  value: string;
  onChange: (value: ClassificationLevel) => void;
  disabled?: boolean;
}

/** C0 (Public) … C4 (Top Secret), each with a coloured shield. An unknown old value shows as empty. */
export function ClassificationSelect({ value, onChange, disabled }: Props) {
  return (
    <Select<ClassificationLevel>
      label={TEXT.generate.classification}
      tooltip={TEXT.generate.classificationTooltip}
      value={isClassificationLevel(value) ? value : ''}
      options={OPTIONS}
      onChange={onChange}
      disabled={disabled}
      required
    />
  );
}
