import { KeyRound, RotateCcw } from 'lucide-react';
import { TEXT } from '../../../shared/config/constants';
import { Button, CopyButton, KeyValueList, Modal, useConfirm } from '../../../shared/ui';
import type { ManagedUser } from '../../../shared/types/users';
import { useLoginDetails } from '../hooks/useLoginDetails';

interface Props {
  /** The user whose details are shown; null closes the dialog. */
  user: ManagedUser | null;
  onClose: () => void;
  /** Called after a reset so the list can show the new status. */
  onReset: () => void;
}

/** Username and current temporary password for one user, with a Reset Password action. */
export function LoginDetailsModal({ user, onClose, onReset }: Props) {
  const U = TEXT.users;
  const confirm = useConfirm();
  const { details, isLoading, isResetting, resetPassword } = useLoginDetails(user, onReset);

  const handleReset = async () => {
    if (!user) {
      return;
    }
    const ok = await confirm({
      title: U.resetConfirmTitle,
      message: U.resetConfirmBody(user.email),
      confirmLabel: U.resetPassword,
      tone: 'danger',
      icon: RotateCcw,
    });
    if (ok) {
      await resetPassword();
    }
  };

  const password = details?.temporaryPassword ?? null;
  const body = !details
    ? null
    : details.passwordSet
      ? U.loginDetailsSetBody
      : password
        ? U.loginDetailsPendingBody
        : U.loginDetailsMissingBody;

  return (
    <Modal
      open={user !== null}
      title={U.loginDetailsTitle}
      onClose={onClose}
      size="sm"
      footer={
        <>
          <Button variant="outline" icon={RotateCcw} loading={isResetting} loadingText={U.resetting} disabled={isLoading} onClick={() => void handleReset()}>
            {U.resetPassword}
          </Button>
          {details && password ? (
            <CopyButton text={U.copyTemplate(window.location.origin, details.username, password)} label={U.copy} successMessage={U.copied} />
          ) : (
            <Button onClick={onClose}>{U.close}</Button>
          )}
        </>
      }
    >
      {isLoading || !details ? (
        <p className="muted login-details__loading">
          <KeyRound size={16} aria-hidden="true" /> {TEXT.users.loading}
        </p>
      ) : (
        <>
          <p className="muted">{body}</p>
          <KeyValueList
            items={[
              { label: U.username, value: details.username },
              {
                label: U.temporaryPassword,
                value: password ?? (details.passwordSet ? U.passwordHidden : U.passwordUnavailable),
                emphasis: password !== null,
              },
            ]}
          />
        </>
      )}
    </Modal>
  );
}
