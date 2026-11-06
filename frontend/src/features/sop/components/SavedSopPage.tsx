import { useNavigate, useParams } from 'react-router-dom';
import { FileQuestion } from 'lucide-react';
import { TEXT } from '../../../shared/config/constants';
import { ROUTES } from '../../../shared/config/routes.config';
import { Button, EmptyState, Spinner } from '../../../shared/ui';
import { useSopExport } from '../hooks/useSopExport';
import { useSavedSop } from '../hooks/useSavedSop';
import { ReviewPage } from './ReviewPage';

/** /sops/:id — loads the saved SOP, shows the editor, and auto-saves edits. */
export function SavedSopPage() {
  const { id = '' } = useParams();
  const navigate = useNavigate();
  const { sop, document, setDocument, status, saveState } = useSavedSop(id);
  const { exporting, exportAs } = useSopExport();
  const L = TEXT.library;

  if (status === 'notFound') {
    return (
      <div className="forbidden">
        <EmptyState
          icon={FileQuestion}
          title={L.notFoundTitle}
          text={L.notFoundText}
          action={<Button onClick={() => void navigate(ROUTES.library)}>{L.backToList}</Button>}
        />
      </div>
    );
  }
  if (status === 'loading' || !sop || !document) {
    return (
      <div className="forbidden muted">
        <Spinner label={L.loading} /> {L.loading}
      </div>
    );
  }
  return (
    <ReviewPage
      document={document}
      sources={sop.sources}
      warnings={sop.warnings}
      saveState={saveState}
      onChange={setDocument}
      exporting={exporting}
      onExport={(format) => void exportAs(document, format)}
      onBack={() => void navigate(ROUTES.library)}
    />
  );
}
