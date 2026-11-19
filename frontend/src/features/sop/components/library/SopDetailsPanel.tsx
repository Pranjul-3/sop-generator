import { Copy, Download, ExternalLink, FileDown, FileText, Trash2 } from 'lucide-react';
import { TEXT } from '../../../../shared/config/constants';
import { formatDateTime } from '../../../../shared/lib/time';
import { TRUNCATE } from '../../../../shared/config/ui.config';
import { Button, DropdownMenu, IconButton, KeyValueList, SidePanel, SidePanelSection, TruncatedText } from '../../../../shared/ui';
import type { ExportFormat, SavedSopSummary } from '../../../../shared/types/sop';
import { ReviewDecision } from '../ReviewDecision';

interface Props {
  sop: SavedSopSummary;
  exporting: ExportFormat | null;
  deleting: boolean;
  onOpen: () => void;
  onExport: (format: ExportFormat) => void;
  onClone: () => void;
  onDelete: () => void;
  onClose: () => void;
}

/**
 * Everything about one SOP beside the list: the review decision, comments, details and task. The footer
 * keeps one line: delete, clone and download as icon buttons (download opens a PDF / Word menu), Open SOP on the right.
 */
export function SopDetailsPanel({ sop, exporting, deleting, onOpen, onExport, onClone, onDelete, onClose }: Props) {
  const L = TEXT.library;
  const D = L.details;
  const { permissions, comments } = sop;
  return (
    <SidePanel
      label={sop.sopName}
      closeLabel={D.close}
      onClose={onClose}
      footer={
        <>
          {permissions.manage && (
            <IconButton icon={Trash2} label={L.deleteSop(sop.sopName)} variant="danger" showTooltip loading={deleting} onClick={onDelete} />
          )}
          {permissions.cloneSop && <IconButton icon={Copy} label={TEXT.workflow.clone} showTooltip onClick={onClone} />}
          {permissions.download && (
            <DropdownMenu
              align="end"
              trigger={({ buttonProps }) => (
                <IconButton icon={Download} label={L.downloadSop(sop.sopName)} showTooltip loading={exporting !== null} {...buttonProps} />
              )}
              items={[
                { label: L.downloadPdf, description: L.downloadPdfHint, icon: FileDown, onSelect: () => onExport('pdf') },
                { label: L.downloadDocx, description: L.downloadDocxHint, icon: FileText, onSelect: () => onExport('docx') },
              ]}
            />
          )}
          <span className="side-panel__spacer" />
          <Button icon={ExternalLink} onClick={onOpen}>
            {D.open}
          </Button>
        </>
      }
    >
      <SidePanelSection title={D.sectionReview}>
        <div className="side-panel__box">
          <ReviewDecision status={sop.status} review={sop.review} />
        </div>
      </SidePanelSection>

      {comments && (
        <SidePanelSection title={D.sectionComments}>
          {comments.total === 0 ? (
            <p className="muted">{D.commentsNone}</p>
          ) : (
            <KeyValueList
              items={[
                { label: D.commentsTotal, value: comments.total },
                { label: D.commentsOpen, value: comments.open },
                { label: D.commentsAwaiting, value: comments.awaitingOwner },
              ]}
            />
          )}
        </SidePanelSection>
      )}

      <SidePanelSection title={D.sectionDetails}>
        <KeyValueList
          items={[
            { label: D.number, value: L.number(sop.sopNumber) },
            { label: D.client, value: <TruncatedText text={sop.clientName} maxChars={TRUNCATE.clientName} /> },
            { label: D.owner, value: <TruncatedText text={sop.ownerEmail} maxChars={TRUNCATE.email} /> },
            { label: D.visibility, value: sop.visibility === 'PUBLIC' ? TEXT.visibility.public : TEXT.visibility.private },
            { label: D.created, value: formatDateTime(sop.createdAt) },
            { label: D.edited, value: formatDateTime(sop.updatedAt) },
            ...(sop.submittedAt ? [{ label: D.submitted, value: formatDateTime(sop.submittedAt) }] : []),
          ]}
        />
      </SidePanelSection>

      {sop.task && (
        <SidePanelSection title={D.sectionTask}>
          <div className="side-panel__box side-panel__text">
            <TruncatedText text={sop.task} maxChars={TRUNCATE.task} lines={4} placement="left" />
          </div>
        </SidePanelSection>
      )}
    </SidePanel>
  );
}
