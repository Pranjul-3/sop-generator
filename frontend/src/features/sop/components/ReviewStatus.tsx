import { useRef } from 'react';
import { createPortal } from 'react-dom';
import { TEXT } from '../../../shared/config/constants';
import { usePopover } from '../../../shared/ui';
import type { SopReview, SopStatus } from '../../../shared/types/sop';
import { ReviewDecision } from './ReviewDecision';
import { StatusChip } from './StatusChip';

/**
 * The status chip in an SOP's title bar. Once approved or rejected it is a small dropdown: clicking
 * shows who decided, when, and the reason or note.
 */
export function ReviewStatus({ status, review }: { status: SopStatus; review: SopReview | null }) {
  const anchorRef = useRef<HTMLButtonElement>(null);
  const popover = usePopover({ anchorRef, align: 'end' });
  if (!review || (status !== 'APPROVED' && status !== 'REJECTED')) {
    return <StatusChip status={status} />;
  }
  return (
    <>
      <StatusChip
        ref={anchorRef}
        status={status}
        onClick={popover.toggle}
        expanded={popover.isOpen}
        label={TEXT.workflow.viewDecision(TEXT.workflow.status[status])}
      />
      {popover.isOpen &&
        createPortal(
          <div ref={popover.floatingRef} className="review-status__popover" style={popover.style} role="dialog" aria-label={TEXT.library.details.sectionReview}>
            <ReviewDecision status={status} review={review} />
          </div>,
          document.body,
        )}
    </>
  );
}
