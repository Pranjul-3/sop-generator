import { useEffect, useId, useRef, type ReactNode } from 'react';
import { X } from 'lucide-react';
import { TEXT } from '../../config/constants';
import { useEscapeKey } from '../../hooks/useEscapeKey';
import { IconButton } from '../button/IconButton';

interface ModalProps {
  open: boolean;
  title: string;
  onClose: () => void;
  size?: 'sm' | 'md';
  footer?: ReactNode;
  /** Role "alertdialog" for confirmations. */
  alert?: boolean;
  children: ReactNode;
}

/** Dialog with backdrop. Closes on Escape and backdrop click; focuses the first control on open. */
export function Modal({ open, title, onClose, size = 'md', footer, alert = false, children }: ModalProps) {
  const titleId = useId();
  const dialogRef = useRef<HTMLDivElement>(null);
  useEscapeKey(open, onClose);

  useEffect(() => {
    if (!open) {
      return;
    }
    const focusable = dialogRef.current?.querySelector<HTMLElement>(
      '.modal__body input, .modal__body textarea, .modal__body select, .modal__footer button:last-child',
    );
    focusable?.focus();
  }, [open]);

  if (!open) {
    return null;
  }
  return (
    <div className="modal-backdrop" onMouseDown={(e) => e.target === e.currentTarget && onClose()}>
      <div ref={dialogRef} className={`modal modal--${size}`} role={alert ? 'alertdialog' : 'dialog'} aria-modal="true" aria-labelledby={titleId}>
        <div className="modal__header">
          <h2 id={titleId} className="modal__title">
            {title}
          </h2>
          <IconButton icon={X} label={TEXT.ui.close} onClick={onClose} />
        </div>
        <div className="modal__body">{children}</div>
        {footer && <div className="modal__footer">{footer}</div>}
      </div>
    </div>
  );
}
