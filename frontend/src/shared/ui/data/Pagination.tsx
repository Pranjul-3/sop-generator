import { ChevronLeft, ChevronRight } from 'lucide-react';
import { TEXT } from '../../config/constants';
import { IconButton } from '../button/IconButton';
import { Select, type SelectOption } from '../form/Select';

interface PaginationProps {
  /** Zero-based page index. */
  page: number;
  pageSize: number;
  total: number;
  onPageChange: (page: number) => void;
  onPageSizeChange?: (size: number) => void;
  pageSizeOptions?: readonly number[];
}

/** "1–10 of 13", rows-per-page picker, and previous/next. */
export function Pagination({ page, pageSize, total, onPageChange, onPageSizeChange, pageSizeOptions }: PaginationProps) {
  const P = TEXT.pagination;
  const pageCount = Math.max(1, Math.ceil(total / pageSize));
  const from = total === 0 ? 0 : page * pageSize + 1;
  const to = Math.min(total, (page + 1) * pageSize);
  const sizeOptions: SelectOption<string>[] = (pageSizeOptions ?? []).map((size) => ({ value: String(size), label: String(size) }));

  return (
    <div className="pagination">
      <span className="pagination__range">{P.range(from, to, total)}</span>
      <div className="pagination__controls">
        {onPageSizeChange && sizeOptions.length > 0 && (
          <div className="pagination__size">
            <span className="muted">{P.perPage}</span>
            <Select<string> label={P.perPage} labelPosition="hidden" value={String(pageSize)} options={sizeOptions} onChange={(value) => onPageSizeChange(Number(value))} />
          </div>
        )}
        <span className="pagination__page">{P.pageOf(page + 1, pageCount)}</span>
        <IconButton icon={ChevronLeft} label={P.previous} size="sm" disabled={page <= 0} onClick={() => onPageChange(page - 1)} />
        <IconButton icon={ChevronRight} label={P.next} size="sm" disabled={page >= pageCount - 1} onClick={() => onPageChange(page + 1)} />
      </div>
    </div>
  );
}
