import { useNavigate, useParams } from 'react-router-dom';
import { FileQuestion, Send } from 'lucide-react';
import { TEXT } from '../../../shared/config/constants';
import { sopPath } from '../../../shared/config/routes.config';
import { Button, EmptyState, Spinner, useConfirm } from '../../../shared/ui';
import { useComments } from '../hooks/useComments';
import { useNameCheck } from '../hooks/useNameCheck';
import { useReviewSettings } from '../hooks/useReviewSettings';
import { listPath } from '../model/listLocation';
import { useSopExport } from '../hooks/useSopExport';
import { useSavedSop } from '../hooks/useSavedSop';
import { ReviewPage } from './ReviewPage';

/** /sops/:id — loads the saved SOP, auto-saves edits, and runs the approval workflow. */
/** isAdmin: the signed-in user is an admin (affects who a public SOP is shared with). isApprover: the approver. */
export function SavedSopPage({ isAdmin, isApprover }: { isAdmin: boolean; isApprover: boolean }) {
  const { id = '' } = useParams();
  const navigate = useNavigate();
  const confirm = useConfirm();
  const saved = useSavedSop(id);
  const { sop, document, status } = saved;
  const nameCheck = useNameCheck(document?.metadata.sopName ?? '', { exceptId: id, knownName: saved.savedName });
  const reviewSettings = useReviewSettings();
  const comments = useComments(id, sop?.permissions.seeComments ?? false);
  const { exporting, exportAs } = useSopExport();
  const L = TEXT.library;
  const W = TEXT.workflow;

  if (status === 'notFound') {
    return (
      <div className="forbidden">
        <EmptyState
          icon={FileQuestion}
          title={L.notFoundTitle}
          text={L.notFoundText}
          action={<Button onClick={() => void navigate(listPath())}>{L.backToList}</Button>}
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

  const submit = async () => {
    const ok = await confirm({ title: W.submitConfirmTitle, message: W.submitConfirmBody, confirmLabel: W.submit, icon: Send });
    if (ok) {
      await saved.submit();
    }
  };

  return (
    <ReviewPage
      sop={sop}
      document={document}
      saveState={saved.saveState}
      readOnly={saved.readOnly}
      nameCheck={{
        status: nameCheck.status,
        onCheck: () => {
          const name = document.metadata.sopName;
          void nameCheck.check().then((available) => available && saved.confirmName(name));
        },
      }}
      nameUnchecked={saved.nameUnchecked}
      ownerIsAdmin={isAdmin}
      reviewSettings={reviewSettings}
      comments={comments}
      isApprover={isApprover}
      changingVisibility={saved.isChangingVisibility}
      busyAction={saved.busyAction}
      exporting={exporting?.id === id ? exporting.format : null}
      onVisibilityChange={(visibility) => void saved.changeVisibility(visibility)}
      onChange={saved.setDocument}
      onSubmit={() => void submit()}
      onReview={async (decision, text) => (decision === 'approve' ? await saved.approve(text) : await saved.reject(text)) !== null}
      onClone={(name) => void saved.cloneAs(name).then((copy) => copy && navigate(sopPath(copy.id)))}
      onExport={(format) => void exportAs(id, format)}
      // Back to the same list tab, status filter, search and page the user came from.
      onBack={() => void navigate(listPath())}
    />
  );
}
