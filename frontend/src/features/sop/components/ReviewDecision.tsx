import { BadgeCheck, CalendarDays, CircleX, Quote } from 'lucide-react';
import { TEXT } from '../../../shared/config/constants';
import { formatDateTime } from '../../../shared/lib/time';
import { PersonChip, RevealChip } from '../../../shared/ui';
import type { SopReview, SopStatus } from '../../../shared/types/sop';

/**
 * Who approved or rejected the SOP and when (the approver and the date as small chips that open on
 * hover to show the name and the date), then the reason or note. Nothing before the first review.
 */
export function ReviewDecision({ status, review }: { status: SopStatus; review: SopReview | null }) {
  const D = TEXT.library.details;
  if (!review || (status !== 'APPROVED' && status !== 'REJECTED')) {
    return <p className="muted">{D.notReviewed}</p>;
  }
  const rejected = status === 'REJECTED';
  const Icon = rejected ? CircleX : BadgeCheck;
  return (
    <div className={`decision ${rejected ? 'decision--rejected' : 'decision--approved'}`}>
      <div className="decision__head">
        <span className="decision__verdict">
          <Icon size={15} aria-hidden="true" />
          {rejected ? D.rejectedBy : D.approvedBy}
        </span>
        <PersonChip name={review.reviewedBy} />
        <RevealChip lead={<CalendarDays size={13} aria-hidden="true" />} text={formatDateTime(review.reviewedAt)} />
      </div>
      <p className="decision__note">
        <Quote size={13} aria-hidden="true" className="decision__quote" />
        <span className="sr-only">{rejected ? D.rejectionReason : D.approvalNote}: </span>
        {review.note || TEXT.workflow.noApprovalNote}
      </p>
    </div>
  );
}
