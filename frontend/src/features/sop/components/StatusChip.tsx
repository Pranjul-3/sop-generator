import { forwardRef } from 'react';
import { ChevronDown } from 'lucide-react';
import { TEXT } from '../../../shared/config/constants';
import { STATUS_TONE } from '../../../shared/config/workflow.config';
import type { SopStatus } from '../../../shared/types/sop';

interface Props {
  status: SopStatus;
  /** "bordered" (default): a clear border in the status colour. "plain": tinted only. */
  variant?: 'bordered' | 'plain';
  /** Makes the chip a button with a small arrow (e.g. to show the review decision). */
  onClick?: () => void;
  /** With onClick: whether what it opens is open. */
  expanded?: boolean;
  /** With onClick: the button's accessible name. */
  label?: string;
}

/** Where the SOP is in the approval workflow (normal case, unlike other chips). Used in list rows and inside an SOP. */
export const StatusChip = forwardRef<HTMLButtonElement, Props>(function StatusChip(
  { status, variant = 'bordered', onClick, expanded, label },
  ref,
) {
  const className = `chip chip--status chip--workflow chip--workflow-${variant} chip--${STATUS_TONE[status]}`;
  const text = TEXT.workflow.status[status];
  if (!onClick) {
    return <span className={className}>{text}</span>;
  }
  return (
    <button ref={ref} type="button" className={`${className} chip--button`} aria-expanded={expanded} aria-label={label} onClick={onClick}>
      {text}
      <ChevronDown size={12} aria-hidden="true" />
    </button>
  );
});
