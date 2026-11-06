import { Plus, Trash2 } from 'lucide-react';
import { TEXT } from '../../../shared/config/constants';
import { Button, IconButton, TextInput } from '../../../shared/ui';
import { removeAt, replaceAt } from '../model/listOps';

interface Column<T> {
  key: keyof T & string;
  label: string;
}

interface RowListEditorProps<T extends { [K in keyof T]: string }> {
  rows: readonly T[];
  columns: readonly Column<T>[];
  emptyRow: () => T;
  onChange: (rows: T[]) => void;
}

/** Edits a list of flat records (definitions, metrics, references) as rows of inputs. */
export function RowListEditor<T extends { [K in keyof T]: string }>({ rows, columns, emptyRow, onChange }: RowListEditorProps<T>) {
  return (
    <div className="row-list">
      {rows.map((row, index) => (
        <div className="row-list__row" key={index}>
          {columns.map((column) => (
            <TextInput
              key={column.key}
              label={column.label}
              value={row[column.key]}
              onChange={(value) => onChange(replaceAt(rows, index, { ...row, [column.key]: value }))}
            />
          ))}
          <IconButton icon={Trash2} label={TEXT.editor.remove} variant="danger" showTooltip onClick={() => onChange(removeAt(rows, index))} />
        </div>
      ))}
      <Button variant="ghost" size="sm" icon={Plus} onClick={() => onChange([...rows, emptyRow()])}>
        {TEXT.editor.addRow}
      </Button>
    </div>
  );
}
