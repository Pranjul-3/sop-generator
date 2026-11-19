import { TEXT } from '../../../shared/config/constants';
import { TextInput } from '../../../shared/ui';

interface Props {
  category: string;
  subcategory: string;
  /** Always called with both values: clearing the category also clears the subcategory. */
  onChange: (value: { category: string; subcategory: string }) => void;
}

const MAX_LENGTH = 100;

/** Optional Category and Subcategory. Subcategory is locked until a category is filled in. */
export function CategoryFields({ category, subcategory, onChange }: Props) {
  const hasCategory = category.trim() !== '';
  return (
    <>
      <TextInput
        label={TEXT.generate.category}
        allow="text"
        maxLength={MAX_LENGTH}
        value={category}
        onChange={(next) => onChange({ category: next, subcategory: next.trim() === '' ? '' : subcategory })}
      />
      <TextInput
        label={TEXT.generate.subcategory}
        allow="text"
        maxLength={MAX_LENGTH}
        value={hasCategory ? subcategory : ''}
        disabled={!hasCategory}
        hint={hasCategory ? undefined : TEXT.generate.subcategoryNeedsCategory}
        onChange={(next) => onChange({ category, subcategory: next })}
      />
    </>
  );
}
