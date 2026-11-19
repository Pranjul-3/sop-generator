import { Building2, Clock, FileText, MessageSquare, User } from 'lucide-react';
import { TEXT } from '../../../../shared/config/constants';
import { STATUS_TONE } from '../../../../shared/config/workflow.config';
import { formatDateTime, formatRelative } from '../../../../shared/lib/time';
import { TRUNCATE } from '../../../../shared/config/ui.config';
import { IconBadge, StatusRow, Tooltip, TruncatedText } from '../../../../shared/ui';
import type { SavedSopSummary } from '../../../../shared/types/sop';
import { StatusChip } from '../StatusChip';

interface Props {
  sop: SavedSopSummary;
  selected: boolean;
  /** Other people's SOPs: show the owner. */
  showOwner: boolean;
  /** The viewer is the approver (comment counts mean "waiting for the author"). */
  isApprover: boolean;
  onSelect: () => void;
}

/** One SOP: status bar, name and facts, comments, status; clicking shows its details beside the list. */
export function SopRow({ sop, selected, showOwner, isApprover, onSelect }: Props) {
  const L = TEXT.library;
  const comments = sop.comments;
  const needsAuthor = comments !== null && comments.awaitingOwner > 0;
  return (
    // The whole row opens the details; the name is the keyboard-focusable button for the same action.
    <StatusRow tone={STATUS_TONE[sop.status]} selected={selected} className="sop-row" onClick={onSelect}>
      <IconBadge icon={FileText} tone="neutral" />
      <div className="sop-row__main">
        <button
          type="button"
          className="sop-row__name"
          aria-label={L.showDetails(sop.sopName)}
          aria-pressed={selected}
          onClick={(event) => {
            event.stopPropagation();
            onSelect();
          }}
        >
          <TruncatedText text={sop.sopName} maxChars={TRUNCATE.sopName} />
        </button>
        <div className="sop-row__facts">
          <span>{L.number(sop.sopNumber)}</span>
          {sop.clientName && (
            <span className="sop-row__fact">
              <Building2 size={12} aria-hidden="true" />
              <TruncatedText text={sop.clientName} maxChars={TRUNCATE.clientName} />
            </span>
          )}
          {showOwner && (
            <span className="sop-row__fact">
              <User size={12} aria-hidden="true" />
              <TruncatedText text={sop.ownerEmail} maxChars={TRUNCATE.email} />
            </span>
          )}
          <Tooltip text={L.editedTip(formatDateTime(sop.updatedAt))} interactive={false} compact>
            <span className="sop-row__fact">
              <Clock size={12} aria-hidden="true" />
              {formatRelative(sop.updatedAt)}
            </span>
          </Tooltip>
        </div>
      </div>
      <span className="sop-row__comments">
        {comments !== null && comments.total > 0 && (
          <Tooltip text={L.commentsTip(comments.open, comments.awaitingOwner)} interactive={false} compact>
            <span className={`sop-row__count ${needsAuthor && !isApprover ? 'sop-row__count--attention' : ''}`}>
              <MessageSquare size={13} aria-hidden="true" />
              {comments.total}
            </span>
          </Tooltip>
        )}
      </span>
      <span className="sop-row__status">
        <StatusChip status={sop.status} />
      </span>
    </StatusRow>
  );
}
