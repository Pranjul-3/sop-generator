import { useState } from 'react';
import { BadgeCheck, CircleX } from 'lucide-react';
import { TEXT } from '../../../shared/config/constants';
import { Button, Modal, TextArea } from '../../../shared/ui';
import type { ReviewSettings } from '../../../shared/types/sop';

export type ReviewDecision = 'approve' | 'reject';

interface Props {
  decision: ReviewDecision | null;
  sopName: string;
  /** Length limits from the server; null while loading. */
  settings: ReviewSettings | null;
  busy: boolean;
  onConfirm: (decision: ReviewDecision, text: string) => void;
  onClose: () => void;
}

/** Approve (optional note) or reject (required reason, length from the server settings). */
export function ReviewDecisionModal({ decision, sopName, settings, busy, onConfirm, onClose }: Props) {
  const [text, setText] = useState('');
  const W = TEXT.workflow;
  const rejecting = decision === 'reject';
  const length = text.trim().length;
  const min = rejecting ? (settings?.rejectionReasonMinChars ?? 1) : 0;
  const max = rejecting ? settings?.rejectionReasonMaxChars : settings?.approvalNoteMaxChars;
  const valid = settings !== null && length >= min && (max === undefined || length <= max);

  const close = () => {
    setText('');
    onClose();
  };

  return (
    <Modal
      open={decision !== null}
      title={rejecting ? W.rejectTitle : W.approveTitle}
      onClose={close}
      size="sm"
      footer={
        <>
          <Button variant="outline" onClick={close} disabled={busy}>
            {W.cancel}
          </Button>
          <Button
            variant={rejecting ? 'danger' : 'success'}
            icon={rejecting ? CircleX : BadgeCheck}
            loading={busy}
            loadingText={rejecting ? W.rejecting : W.approving}
            disabled={!valid}
            onClick={() => decision && onConfirm(decision, text.trim())}
          >
            {rejecting ? W.reject : W.approve}
          </Button>
        </>
      }
    >
      <p className="muted">{rejecting ? W.rejectBody : W.approveBody(sopName)}</p>
      <TextArea
        label={rejecting ? W.rejectionReason : W.approvalNote}
        value={text}
        onChange={setText}
        rows={4}
        maxLength={max}
        showCount={max !== undefined}
        required={rejecting}
        hint={rejecting && settings ? W.reasonLength(settings.rejectionReasonMinChars, settings.rejectionReasonMaxChars) : undefined}
        error={rejecting && length > 0 && length < min ? W.reasonTooShort(min) : undefined}
      />
    </Modal>
  );
}
