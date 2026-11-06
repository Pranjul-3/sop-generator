import { useMemo, useRef } from 'react';
import { FileDown, FileText } from 'lucide-react';
import { TEXT } from '../../../shared/config/constants';
import { useScrollSpy } from '../../../shared/hooks';
import { Button, Page, PageFooter, SaveIndicator, TitleBar, type SaveState } from '../../../shared/ui';
import type { ExportFormat, LearnSearchHit, SopDocument } from '../../../shared/types/sop';
import { ReviewInspector } from './ReviewInspector';
import { SopEditor } from './SopEditor';
import { sectionDomId, sectionSummaries } from './sopSections';

interface Props {
  document: SopDocument;
  sources: readonly LearnSearchHit[];
  warnings: readonly string[];
  /** Auto-save status shown next to the title. */
  saveState: SaveState;
  onChange: (document: SopDocument) => void;
  exporting: ExportFormat | null;
  onExport: (format: ExportFormat) => void;
  onBack: () => void;
}

/** Editor and inspector side by side; each pane scrolls on its own, so nothing is hidden at the bottom. */
export function ReviewPage({ document, sources, warnings, saveState, onChange, exporting, onExport, onBack }: Props) {
  const editorRef = useRef<HTMLDivElement>(null);
  const busy = exporting !== null;
  const { metadata, content } = document;
  const R = TEXT.reviewPage;

  const sectionIds = useMemo(() => sectionSummaries(content).map((s) => sectionDomId(s.key)), [content]);
  const activeSectionId = useScrollSpy(sectionIds, editorRef);
  const stepCount = content.procedure.reduce((n, p) => n + p.steps.length, 0);

  return (
    <Page
      bodyScroll={false}
      header={
        <TitleBar
          title={metadata.sopName}
          subtitle={R.subtitle(metadata.sopNumber, metadata.clientName, stepCount, sources.length)}
          onBack={onBack}
          backLabel={R.back}
          actions={
            <SaveIndicator
              state={saveState}
              labels={{ saving: R.saveSaving, saved: R.saveSaved, unsaved: R.saveUnsaved, error: R.saveFailed }}
            />
          }
        />
      }
      footer={
        <PageFooter hint={R.footerHint}>
          <Button variant="outline" icon={FileText} loading={exporting === 'docx'} loadingText={TEXT.export.exporting} disabled={busy} onClick={() => onExport('docx')}>
            {TEXT.export.docx}
          </Button>
          <Button icon={FileDown} loading={exporting === 'pdf'} loadingText={TEXT.export.exporting} disabled={busy} onClick={() => onExport('pdf')}>
            {TEXT.export.pdf}
          </Button>
        </PageFooter>
      }
    >
      <div className="review">
        <div className="review__editor" ref={editorRef}>
          <SopEditor document={document} onChange={onChange} />
        </div>
        <aside className="review__inspector">
          <ReviewInspector content={content} sources={sources} warnings={warnings} activeSectionId={activeSectionId} />
        </aside>
      </div>
    </Page>
  );
}
