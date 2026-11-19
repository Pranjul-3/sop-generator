import { useState } from 'react';
import { Copy } from 'lucide-react';
import { TEXT } from '../../../shared/config/constants';
import { Button, Modal } from '../../../shared/ui';
import { useNameCheck } from '../hooks/useNameCheck';
import { SopNameField } from './SopNameField';

interface Props {
  open: boolean;
  /** The current SOP's name; the dialog suggests "<name> (Copy)". */
  sourceName: string;
  busy: boolean;
  onClone: (name: string) => void;
  onClose: () => void;
}

/** Name for the copy: prefilled, but the user checks it themselves before Clone is enabled. */
export function CloneModal({ open, sourceName, busy, onClone, onClose }: Props) {
  // Mounted only while open, so the name starts fresh each time.
  return open ? <CloneForm sourceName={sourceName} busy={busy} onClone={onClone} onClose={onClose} /> : null;
}

function CloneForm({ sourceName, busy, onClone, onClose }: Omit<Props, 'open'>) {
  const W = TEXT.workflow;
  const [name, setName] = useState(`${sourceName}${W.cloneNameSuffix}`);
  const nameCheck = useNameCheck(name);
  return (
    <Modal
      open
      title={W.cloneTitle}
      onClose={onClose}
      size="sm"
      footer={
        <>
          <Button variant="outline" onClick={onClose} disabled={busy}>
            {W.cancel}
          </Button>
          <Button icon={Copy} loading={busy} loadingText={W.cloning} disabled={!nameCheck.isAvailable} onClick={() => onClone(name)}>
            {W.clone}
          </Button>
        </>
      }
    >
      <p className="muted">{W.cloneBody}</p>
      <SopNameField label={W.cloneName} value={name} onChange={setName} status={nameCheck.status} onCheck={() => void nameCheck.check()} />
    </Modal>
  );
}
