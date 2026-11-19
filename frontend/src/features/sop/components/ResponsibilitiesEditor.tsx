import { Plus, Trash2 } from 'lucide-react';
import { TEXT } from '../../../shared/config/constants';
import { Button, IconButton, LinesField, TextInput, useReadOnly } from '../../../shared/ui';
import type { Responsibility } from '../../../shared/types/sop';
import { removeAt, replaceAt } from '../model/listOps';

interface Props {
  items: readonly Responsibility[];
  onChange: (items: Responsibility[]) => void;
}

export function ResponsibilitiesEditor({ items, onChange }: Props) {
  const readOnly = useReadOnly();
  return (
    <div className="stack">
      {items.map((item, index) => (
        <div className="card" key={index}>
          <div className="card__header">
            <TextInput label={TEXT.editor.role} value={item.role} onChange={(role) => onChange(replaceAt(items, index, { ...item, role }))} />
            {!readOnly && <IconButton icon={Trash2} label={TEXT.editor.remove} variant="danger" showTooltip onClick={() => onChange(removeAt(items, index))} />}
          </div>
          <LinesField label={TEXT.editor.tasks} items={item.tasks} onChange={(tasks) => onChange(replaceAt(items, index, { ...item, tasks }))} />
        </div>
      ))}
      {!readOnly && (<Button variant="ghost" size="sm" icon={Plus} onClick={() => onChange([...items, { role: '', tasks: [] }])}>
        {TEXT.editor.addRow}
      </Button>)}
    </div>
  );
}
