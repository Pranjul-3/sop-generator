import type { ReactNode } from 'react';
import type { LucideIcon } from 'lucide-react';
import { TEXT } from '../../config/constants';
import { UI_CONFIG } from '../../config/ui.config';
import { EmptyState } from '../layout/EmptyState';

export interface DataTableColumn<T> {
  key: string;
  header: string;
  render: (row: T) => ReactNode;
  align?: 'start' | 'end';
  /** Hide this column on small screens. */
  hideOnMobile?: boolean;
  /** Header read by screen readers only (e.g. an actions column). */
  visuallyHiddenHeader?: boolean;
}

interface DataTableProps<T> {
  columns: readonly DataTableColumn<T>[];
  rows: readonly T[];
  rowKey: (row: T) => string;
  loading?: boolean;
  emptyIcon: LucideIcon;
  emptyText?: string;
  /** Shown under the rows, e.g. <Pagination>. */
  footer?: ReactNode;
}

export function DataTable<T>({ columns, rows, rowKey, loading = false, emptyIcon, emptyText = TEXT.ui.noData, footer }: DataTableProps<T>) {
  const cellClass = (column: DataTableColumn<T>) =>
    [column.align === 'end' ? 'table__cell--end' : '', column.hideOnMobile ? 'hide-sm' : ''].filter(Boolean).join(' ') || undefined;

  return (
    <div className="data-table">
      <div className="table-wrap">
      <table className="table">
        <thead>
          <tr>
            {columns.map((column) => (
              <th key={column.key} className={cellClass(column)}>
                {column.visuallyHiddenHeader ? <span className="sr-only">{column.header}</span> : column.header}
              </th>
            ))}
          </tr>
        </thead>
        <tbody>
          {loading
            ? Array.from({ length: UI_CONFIG.tableSkeletonRows }, (_, i) => (
                <tr key={i}>
                  <td colSpan={columns.length}>
                    <span className="skeleton skeleton--row" />
                  </td>
                </tr>
              ))
            : rows.map((row) => (
                <tr key={rowKey(row)}>
                  {columns.map((column) => (
                    <td key={column.key} className={cellClass(column)}>
                      {column.render(row)}
                    </td>
                  ))}
                </tr>
              ))}
        </tbody>
      </table>
      {!loading && rows.length === 0 && <EmptyState icon={emptyIcon} text={emptyText} />}
      </div>
      {footer && <div className="table-footer">{footer}</div>}
    </div>
  );
}
