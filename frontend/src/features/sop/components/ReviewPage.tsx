import { useMemo, useRef } from 'react';
import { Eye, FileDown, FileText } from 'lucide-react';
import { TEXT } from '../../../shared/config/constants';
import { useScrollSpy } from '../../../shared/hooks';
import { Button, Chip, Page, PageFooter, ReadOnlyProvider, SaveIndicator, TitleBar, Tooltip, type SaveState } from '../../../shared/ui';
import type { ExportFormat, LearnSearchHit, SopDocument, Visibility } from '../../../shared/types/sop';
import { VisibilityField } from './VisibilityField';
import { ReviewInspector } from './ReviewInspector';
import { SopEditor } from './SopEditor';
import { sectionDomId, sectionSummaries } from './sopSections';

interface Props {
  document: SopDocument;
  sources: readonly LearnSearchHit[];
  warnings: readonly string[];
  /** Auto-save status shown next to the title. */
  saveState: SaveState;
  /** Someone else's SOP: view and download only. */
  readOnly: boolean;
  ownerEmail: string;
  visibility: Visibility;
  /** Only meaningful for the owner (readOnly = false): the owner is an admin. */
  ownerIsAdmin: boolean;
  changingVisibility: boolean;
  onVisibilityChange: (visibility: Visibility) => void;
  onChange: (document: SopDocument) => void;
  exporting: ExportFormat | null;
  onExport: (format: ExportFormat) => void;
  onBack: () => void;
}

/** Editor and inspector side by side; each pane scrolls on its own, so nothing is hidden at the bottom. */
export function ReviewPage({
  document,
  sources,
  warnings,
  saveState,
  readOnly,
  ownerEmail,
  visibility,
  ownerIsAdmin,
  changingVisibility,
  onVisibilityChange,
  onChange,
  exporting,
  onExport,
  onBack,
}: Props) {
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
            readOnly ? (
              <Tooltip text={TEXT.visibility.viewOnlyTip(ownerEmail)} interactive={false}>
                <Chip tone="neutral">
                  <Eye size={12} aria-hidden="true" /> {TEXT.visibility.viewOnly}
                </Chip>
              </Tooltip>
            ) : (
              <>
                <SaveIndicator
                  state={saveState}
                  labels={{ saving: R.saveSaving, saved: R.saveSaved, unsaved: R.saveUnsaved, error: R.saveFailed }}
                />
                <VisibilityField
                  variant="compact"
                  value={visibility}
                  onChange={onVisibilityChange}
                  ownerIsAdmin={ownerIsAdmin}
                  disabled={changingVisibility}
                />
              </>
            )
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
          <ReadOnlyProvider readOnly={readOnly}>
            <SopEditor document={document} onChange={onChange} />
          </ReadOnlyProvider>
        </div>
        <aside className="review__inspector">
          <ReviewInspector content={content} sources={sources} warnings={warnings} activeSectionId={activeSectionId} />
        </aside>
      </div>
    </Page>
  );
}
