import { useMemo, useRef, useState, type ReactNode } from 'react';
import { BadgeCheck, CircleX, Copy, Eye, FileDown, FileText, Send } from 'lucide-react';
import { TEXT } from '../../../shared/config/constants';
import { useScrollSpy } from '../../../shared/hooks';
import { TRUNCATE } from '../../../shared/config/ui.config';
import { Button, Chip, Page, PageFooter, ReadOnlyProvider, SaveIndicator, TitleBar, Tooltip, TruncatedText, revealAccordion, type SaveState } from '../../../shared/ui';
import type { ExportFormat, ReviewSettings, SavedSop, SopDocument, Visibility } from '../../../shared/types/sop';
import type { WorkflowAction } from '../hooks/useSavedSop';
import type { useComments } from '../hooks/useComments';
import { CommentsContext, type CommentsControl } from './comments/commentsContext';
import { CommentsPanel } from './comments/CommentsPanel';
import { NewCommentModal } from './comments/NewCommentModal';
import { anchorSection } from '../model/sopLines';
import { CloneModal } from './CloneModal';
import { ReviewStatus } from './ReviewStatus';
import { ReviewDecisionModal, type ReviewDecision } from './ReviewDecisionModal';
import { ReviewInspector, initialInspectorTab, type InspectorTab } from './ReviewInspector';
import type { NameCheckControl } from './MetadataEditor';
import { SopEditor } from './SopEditor';
import { VisibilityField } from './VisibilityField';
import { sectionDomId, sectionSummaries } from './sopSections';

interface Props {
  sop: SavedSop;
  /** The edited document (may be ahead of sop.document until saved). */
  document: SopDocument;
  /** Auto-save status shown next to the title. */
  saveState: SaveState;
  /** Not editable by this user now (someone else's, waiting for approval or approved). */
  readOnly: boolean;
  /** Renaming: the new name must be checked before it is saved or submitted. */
  nameCheck?: NameCheckControl;
  nameUnchecked: boolean;
  /** Only meaningful for the owner: the owner is an admin. */
  ownerIsAdmin: boolean;
  reviewSettings: ReviewSettings | null;
  /** Review comment threads (empty when the user may not see them). */
  comments: ReturnType<typeof useComments>;
  /** The signed-in user is the approver. */
  isApprover: boolean;
  changingVisibility: boolean;
  busyAction: WorkflowAction | null;
  exporting: ExportFormat | null;
  onVisibilityChange: (visibility: Visibility) => void;
  onChange: (document: SopDocument) => void;
  onSubmit: () => void;
  onReview: (decision: ReviewDecision, text: string) => Promise<boolean>;
  onClone: (name: string) => void;
  onExport: (format: ExportFormat) => void;
  onBack: () => void;
}

/**
 * Editor and inspector side by side; each pane scrolls on its own. The footer shows what the
 * user may do now (from sop.permissions): submit, approve/reject, clone and download.
 */
export function ReviewPage({
  sop,
  document,
  saveState,
  readOnly,
  nameCheck,
  nameUnchecked,
  ownerIsAdmin,
  reviewSettings,
  comments,
  isApprover,
  changingVisibility,
  busyAction,
  exporting,
  onVisibilityChange,
  onChange,
  onSubmit,
  onReview,
  onClone,
  onExport,
  onBack,
}: Props) {
  const editorRef = useRef<HTMLDivElement>(null);
  const [decision, setDecision] = useState<ReviewDecision | null>(null);
  const [cloning, setCloning] = useState(false);
  const [tab, setTab] = useState<InspectorTab>(() => (sop.permissions.seeComments && sop.status !== 'DRAFT' ? 'comments' : initialInspectorTab(sop.warnings)));
  const [sectionFilter, setSectionFilter] = useState<string | null>(null);
  const [newCommentSection, setNewCommentSection] = useState<string | null>(null);
  const { metadata, content } = document;
  const { permissions } = sop;
  const R = TEXT.reviewPage;
  const W = TEXT.workflow;
  const busy = busyAction !== null || exporting !== null;

  const sectionIds = useMemo(() => sectionSummaries(content).map((s) => sectionDomId(s.key)), [content]);
  const activeSectionId = useScrollSpy(sectionIds, editorRef);
  const stepCount = content.procedure.reduce((n, p) => n + p.steps.length, 0);
  const C = TEXT.comments;

  const commentsControl = useMemo<CommentsControl | null>(() => {
    if (!permissions.seeComments) {
      return null;
    }
    return {
      openCount: (key) => comments.threads.filter((t) => !t.resolved && anchorSection(t.anchor) === key).length,
      canStart: permissions.startThread,
      start: (key) => setNewCommentSection(key),
      show: (key) => {
        setSectionFilter(key);
        setTab('comments');
      },
    };
  }, [permissions.seeComments, permissions.startThread, comments.threads]);
  const submitBlocker = nameUnchecked
    ? TEXT.nameCheck.renameHint
    : comments.unanswered > 0
      ? C.unansweredBlock(comments.unanswered)
      : !permissions.submit
        ? C.noChanges
        : null;

  /** A disabled button with the reason as tooltip, or the button itself. */
  const withReason = (button: ReactNode, reason: string | null) =>
    reason ? (
      <Tooltip text={reason} interactive={false}>
        {button}
      </Tooltip>
    ) : (
      button
    );

  /** Shown only once the SOP is approved. */
  const downloadButton = (format: ExportFormat) => {
    const isPdf = format === 'pdf';
    return (
      <Button
        variant={isPdf ? 'primary' : 'outline'}
        icon={isPdf ? FileDown : FileText}
        loading={exporting === format}
        loadingText={TEXT.export.exporting}
        disabled={busy}
        onClick={() => onExport(format)}
      >
        {isPdf ? TEXT.export.pdf : TEXT.export.docx}
      </Button>
    );
  };

  return (
    <Page
      bodyScroll={false}
      header={
        <TitleBar
          title={<TruncatedText text={metadata.sopName} maxChars={TRUNCATE.sopName} placement="bottom" />}
          subtitle={
            <>
              {R.subtitleNumber(metadata.sopNumber)}
              {R.separator}
              <TruncatedText text={metadata.clientName} maxChars={TRUNCATE.clientName} placement="bottom" />
              {R.separator}
              {R.subtitleCounts(stepCount, sop.sources.length)}
            </>
          }
          onBack={onBack}
          backLabel={R.back}
          actions={
            <>
              {!(isApprover && sop.status === 'SUBMITTED') && <ReviewStatus status={sop.status} review={sop.review} />}
              {!sop.mine && (
                <Tooltip text={TEXT.visibility.viewOnlyTip(sop.ownerEmail)} interactive={false}>
                  <Chip tone="neutral">
                    <Eye size={12} aria-hidden="true" /> {TEXT.visibility.viewOnly}
                  </Chip>
                </Tooltip>
              )}
              {permissions.edit && (
                <SaveIndicator
                  state={saveState}
                  labels={{ saving: R.saveSaving, saved: R.saveSaved, unsaved: R.saveUnsaved, error: R.saveFailed }}
                />
              )}
              {permissions.manage && (
                <VisibilityField
                  variant="compact"
                  value={sop.visibility}
                  onChange={onVisibilityChange}
                  ownerIsAdmin={ownerIsAdmin}
                  disabled={changingVisibility}
                />
              )}
            </>
          }
        />
      }
      footer={
        <PageFooter hint={permissions.edit ? R.footerHint : undefined}>
          {permissions.cloneSop && (
            <Button variant="outline" icon={Copy} disabled={busy} onClick={() => setCloning(true)}>
              {W.clone}
            </Button>
          )}
          {permissions.review && (
            <>
              <Button variant="danger" icon={CircleX} disabled={busy} onClick={() => setDecision('reject')}>
                {W.reject}
              </Button>
              <Button variant="success" icon={BadgeCheck} disabled={busy} onClick={() => setDecision('approve')}>
                {W.approve}
              </Button>
            </>
          )}
          {permissions.download && (
            <>
              {downloadButton('docx')}
              {downloadButton('pdf')}
            </>
          )}
          {permissions.edit &&
            withReason(
              <Button
                icon={Send}
                loading={busyAction === 'submit'}
                loadingText={W.submitting}
                disabled={busy || submitBlocker !== null}
                onClick={onSubmit}
              >
                {W.submit}
              </Button>,
              submitBlocker,
            )}
        </PageFooter>
      }
    >
      <div className="review">
        <div className="review__editor stack" ref={editorRef}>
          <CommentsContext.Provider value={commentsControl}>
            <ReadOnlyProvider readOnly={readOnly}>
              <SopEditor document={document} onChange={onChange} nameCheck={readOnly ? undefined : nameCheck} />
            </ReadOnlyProvider>
          </CommentsContext.Provider>
        </div>
        <aside className="review__inspector">
          <ReviewInspector
            content={content}
            sources={sop.sources}
            warnings={sop.warnings}
            activeSectionId={activeSectionId}
            tab={tab}
            onTabChange={(next) => {
              setTab(next);
              setSectionFilter(null);
            }}
            comments={
              permissions.seeComments
                ? {
                    // The same number for everyone: comments (threads) on this SOP.
                    badge: comments.threads.length,
                    panel: (
                      <CommentsPanel
                        threads={comments.threads}
                        document={document}
                        isApprover={isApprover}
                        canStart={permissions.startThread}
                        canReply={permissions.reply}
                        canReopen={isApprover && permissions.reply}
                        sectionFilter={sectionFilter}
                        onClearFilter={() => setSectionFilter(null)}
                        busyId={comments.busyId}
                        maxChars={reviewSettings?.commentMaxChars}
                        summary={comments.summary}
                        onStart={() => setNewCommentSection(sectionFilter ?? 'purpose')}
                        onReply={comments.reply}
                        onResolve={(threadId, resolved) => void comments.setResolved(threadId, resolved)}
                        onSummarize={() => void comments.summarize()}
                      />
                    ),
                  }
                : undefined
            }
          />
        </aside>
      </div>
      <ReviewDecisionModal
        decision={decision}
        sopName={metadata.sopName}
        settings={reviewSettings}
        busy={busyAction === 'approve' || busyAction === 'reject'}
        onConfirm={(chosen, text) =>
          void onReview(chosen, text).then((done) => {
            if (done) {
              setDecision(null);
            }
          })
        }
        onClose={() => setDecision(null)}
      />
      <NewCommentModal
        sectionKey={newCommentSection}
        document={document}
        maxChars={reviewSettings?.commentMaxChars}
        busy={comments.busyId === 'new'}
        onSend={(anchor, quote, body) =>
          comments.start(anchor, quote, body).then((sent) => {
            if (sent) {
              setTab('comments');
              setSectionFilter(null);
              revealAccordion(sectionDomId(anchorSection(anchor)));
            }
            return sent;
          })
        }
        onClose={() => setNewCommentSection(null)}
      />
      <CloneModal open={cloning} sourceName={sop.document.metadata.sopName} busy={busyAction === 'clone'} onClone={onClone} onClose={() => setCloning(false)} />
    </Page>
  );
}
