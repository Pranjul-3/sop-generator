import { useState } from 'react';
import { CircleCheck, MessageSquare, MessageSquarePlus, RefreshCw, RotateCcw, Send, Sparkles } from 'lucide-react';
import { TEXT } from '../../../../shared/config/constants';
import { formatDateTime, formatRelative } from '../../../../shared/lib/time';
import { Avatar, Button, Chip, EmptyState, TextArea, Tooltip } from '../../../../shared/ui';
import type { CommentThread, CommentsSummary, SopDocument } from '../../../../shared/types/sop';
import { anchorLabel, anchorSection } from '../../model/sopLines';

interface Props {
  threads: readonly CommentThread[];
  document: SopDocument;
  /** The approver (sees "waiting for the author" instead of "needs your reply"; may resolve). */
  isApprover: boolean;
  canStart: boolean;
  canReply: boolean;
  /** Reopen resolved threads (the approver, before approval). Resolving is allowed to whoever may reply. */
  canReopen: boolean;
  /** Only this section's threads; null = all. */
  sectionFilter: string | null;
  onClearFilter: () => void;
  busyId: string | null;
  maxChars: number | undefined;
  /** AI summary of all comments; null while loading. */
  summary: CommentsSummary | null;
  onStart: () => void;
  onReply: (threadId: string, body: string) => Promise<boolean>;
  onResolve: (threadId: string, resolved: boolean) => void;
  onSummarize: () => void;
}

/** The comments tab of the inspector: threads oldest first, open ones before resolved ones. */
export function CommentsPanel({
  threads,
  document,
  isApprover,
  canStart,
  canReply,
  canReopen,
  sectionFilter,
  onClearFilter,
  busyId,
  maxChars,
  summary,
  onStart,
  onReply,
  onResolve,
  onSummarize,
}: Props) {
  const C = TEXT.comments;
  const shown = threads
    .filter((t) => sectionFilter === null || anchorSection(t.anchor) === sectionFilter)
    .sort((a, b) => Number(a.resolved) - Number(b.resolved));

  return (
    <div className="stack">
      <p className="muted">{isApprover ? C.approverIntro : C.intro}</p>
      {summary?.offered && <SummaryBox summary={summary} busy={busyId === 'summary'} onSummarize={onSummarize} />}
      <div className="comments__bar">
        {sectionFilter && (
          <Chip tone="info" tooltip={TEXT.workflow.filterAll}>
            <button type="button" className="comments__filter" onClick={onClearFilter}>
              {anchorLabel(document, sectionFilter)} ×
            </button>
          </Chip>
        )}
        {canStart && (
          <Button size="sm" variant="outline" icon={MessageSquarePlus} onClick={onStart}>
            {C.add}
          </Button>
        )}
      </div>
      {shown.length === 0 ? (
        <EmptyState icon={MessageSquare} title={C.empty} text="" />
      ) : (
        <ul className="threads">
          {shown.map((thread) => (
            <ThreadCard
              key={thread.id}
              thread={thread}
              label={anchorLabel(document, thread.anchor)}
              isApprover={isApprover}
              canReply={canReply && !thread.resolved}
              canReopen={canReopen}
              busy={busyId === thread.id}
              maxChars={maxChars}
              onReply={(body) => onReply(thread.id, body)}
              onResolve={(resolved) => onResolve(thread.id, resolved)}
            />
          ))}
        </ul>
      )}
    </div>
  );
}

interface ThreadProps {
  thread: CommentThread;
  label: string;
  isApprover: boolean;
  canReply: boolean;
  canReopen: boolean;
  busy: boolean;
  maxChars: number | undefined;
  onReply: (body: string) => Promise<boolean>;
  onResolve: (resolved: boolean) => void;
}

function ThreadCard({
  thread,
  label,
  isApprover,
  canReply,
  canReopen,
  busy,
  maxChars,
  onReply,
  onResolve,
}: ThreadProps) {
  const C = TEXT.comments;
  const [reply, setReply] = useState('');
  const status = thread.resolved ? (
    <Chip tone="neutral">{C.resolved}</Chip>
  ) : thread.awaitingOwner ? (
    <Chip tone="warning">{isApprover ? C.awaitingOwnerApprover : C.awaitingOwner}</Chip>
  ) : (
    <Chip tone="success">{C.answered}</Chip>
  );
  const valid = reply.trim().length > 0 && (maxChars === undefined || reply.trim().length <= maxChars);

  return (
    <li className={`thread ${thread.resolved ? 'thread--resolved' : ''}`}>
      <div className="thread__head">
        <span className="thread__anchor">{label}</span>
        {status}
      </div>
      {thread.quote && <blockquote className="comment-quote">{thread.quote}</blockquote>}
      <ol className="thread__comments">
        {thread.comments.map((comment) => (
          <li key={comment.id} className="comment">
            <Avatar name={comment.authorName} size={22} tone="soft" />
            <div className="comment__main">
              <div className="comment__meta">
                <span className="comment__author">{comment.authorName}</span>
                <span className="comment__role">{comment.fromOwner ? C.roleOwner : C.roleApprover}</span>
                <Tooltip text={formatDateTime(comment.createdAt)} interactive={false} compact>
                  <span className="comment__time">{formatRelative(comment.createdAt)}</span>
                </Tooltip>
              </div>
              <p className="comment__body">{comment.body}</p>
            </div>
          </li>
        ))}
      </ol>
      {canReply && (
        <div className="thread__reply">
          <TextArea
            label={C.replyLabel}
            labelPosition="hidden"
            placeholder={C.replyPlaceholder}
            value={reply}
            onChange={setReply}
            rows={2}
            maxLength={maxChars}
          />
          <div className="thread__actions">
            {canReply && (
              <Button size="sm" variant="ghost" icon={CircleCheck} disabled={busy} onClick={() => onResolve(true)}>
                {C.resolve}
              </Button>
            )}
            <Button
              size="sm"
              icon={Send}
              loading={busy}
              loadingText={C.sending}
              disabled={!valid}
              onClick={() => void onReply(reply.trim()).then((sent) => sent && setReply(''))}
            >
              {C.sendReply}
            </Button>
          </div>
        </div>
      )}
      {thread.resolved && canReopen && (
        <div className="thread__actions">
          <Button size="sm" variant="ghost" icon={RotateCcw} disabled={busy} onClick={() => onResolve(false)}>
            {C.reopen}
          </Button>
        </div>
      )}
    </li>
  );
}


/** Once the SOP has many comments: the AI summary of the whole discussion, or a button to make (or update) it. */
function SummaryBox({ summary, busy, onSummarize }: { summary: CommentsSummary; busy: boolean; onSummarize: () => void }) {
  const C = TEXT.comments;
  if (!summary.summary) {
    return (
      <div className="thread-summary thread-summary--offer">
        <span className="muted">{C.summaryOffer(summary.commentCount)}</span>
        <Button size="sm" variant="outline" icon={Sparkles} loading={busy} loadingText={C.summarizing} onClick={onSummarize}>
          {C.summarize}
        </Button>
      </div>
    );
  }
  return (
    <div className="thread-summary">
      <div className="thread-summary__head">
        <span className="thread-summary__title">
          <Sparkles size={13} aria-hidden="true" /> {C.summaryTitle}
        </span>
        {!summary.current && (
          <Button size="sm" variant="ghost" icon={RefreshCw} loading={busy} loadingText={C.summarizing} onClick={onSummarize}>
            {C.summaryRefresh}
          </Button>
        )}
      </div>
      <p className="thread-summary__text">{summary.summary}</p>
      <span className="muted">{summary.current ? C.summaryNote : C.summaryOutdated}</span>
    </div>
  );
}
