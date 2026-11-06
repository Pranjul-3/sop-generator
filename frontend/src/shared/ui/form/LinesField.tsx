import { useState } from 'react';
import { fromLines, toLines } from '../../lib/lines';
import { TextArea } from './TextArea';

interface LinesFieldProps {
  label: string;
  items: readonly string[];
  onChange: (items: string[]) => void;
  hint?: string;
  rows?: number;
}

/**
 * Edits a list as a textarea with one item per line. The list updates on blur, so blank
 * lines can be typed freely while editing.
 */
export function LinesField({ label, items, onChange, hint, rows }: LinesFieldProps) {
  const [draft, setDraft] = useState(() => toLines(items));
  return (
    <TextArea
      label={label}
      hint={hint}
      value={draft}
      rows={rows ?? Math.max(2, items.length + 1)}
      onChange={setDraft}
      onBlur={() => onChange(fromLines(draft))}
    />
  );
}
