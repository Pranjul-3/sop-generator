import { useState } from 'react';
import { MessageSquarePlus } from 'lucide-react';
import { TEXT } from '../../../../shared/config/constants';
import { Button, Modal, Select, TextArea, type SelectOption } from '../../../../shared/ui';
import type { SopDocument } from '../../../../shared/types/sop';
import { COMMENT_SECTIONS, sectionLines } from '../../model/sopLines';

interface Props {
  /** The section to start with; null = closed. */
  sectionKey: string | null;
  document: SopDocument;
  /** From the server's review settings. */
  maxChars: number | undefined;
  busy: boolean;
  onSend: (anchor: string, quote: string, body: string) => Promise<boolean>;
  onClose: () => void;
}

/** The approver picks a section and one of its lines (or the whole section) and writes a comment. */
export function NewCommentModal(props: Props) {
  // Mounted only while open, so the choices start fresh each time.
  return props.sectionKey ? <NewCommentForm {...props} sectionKey={props.sectionKey} /> : null;
}

function NewCommentForm({ sectionKey, document, maxChars, busy, onSend, onClose }: Props & { sectionKey: string }) {
  const C = TEXT.comments;
  const [section, setSection] = useState(sectionKey);
  const [anchor, setAnchor] = useState(sectionKey);
  const [body, setBody] = useState('');
  const lines = sectionLines(document, section);

  const sectionOptions: SelectOption<string>[] = COMMENT_SECTIONS.map(([key, title]) => ({ value: key, label: title }));
  const lineOptions: SelectOption<string>[] = [
    { value: section, label: C.wholeSectionOption },
    ...lines.map((line) => ({ value: line.anchor, label: C.lineOf(line.position, line.text) })),
  ];
  const quote = lines.find((line) => line.anchor === anchor)?.text ?? '';
  const valid = body.trim().length > 0 && (maxChars === undefined || body.trim().length <= maxChars);

  return (
    <Modal
      open
      title={C.modalTitle}
      onClose={onClose}
      footer={
        <>
          <Button variant="outline" onClick={onClose} disabled={busy}>
            {C.cancel}
          </Button>
          <Button
            icon={MessageSquarePlus}
            loading={busy}
            loadingText={C.sending}
            disabled={!valid}
            onClick={() => void onSend(anchor, quote, body.trim()).then((sent) => sent && onClose())}
          >
            {C.send}
          </Button>
        </>
      }
    >
      <div className="grid">
        <Select<string>
          label={C.section}
          value={section}
          options={sectionOptions}
          onChange={(key) => {
            setSection(key);
            setAnchor(key);
          }}
        />
        <Select<string> label={C.lineLabel} value={anchor} options={lineOptions} onChange={setAnchor} />
      </div>
      {quote && <blockquote className="comment-quote">{quote}</blockquote>}
      <TextArea label={C.body} value={body} onChange={setBody} rows={4} maxLength={maxChars} showCount={maxChars !== undefined} required />
    </Modal>
  );
}
