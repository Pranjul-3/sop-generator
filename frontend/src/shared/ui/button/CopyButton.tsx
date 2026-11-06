import { Check, Copy } from 'lucide-react';
import { TEXT } from '../../config/constants';
import { useClipboard } from '../../hooks/useClipboard';
import { Button, type ButtonSize, type ButtonVariant } from './Button';

interface CopyButtonProps {
  text: string;
  label?: string;
  successMessage?: string;
  variant?: ButtonVariant;
  size?: ButtonSize;
}

/** Copies `text` to the clipboard; shows a check and a toast on success. */
export function CopyButton({ text, label = TEXT.ui.copy, successMessage, variant = 'outline', size = 'md' }: CopyButtonProps) {
  const { copy, copied } = useClipboard();
  return (
    <Button variant={variant} size={size} icon={copied ? Check : Copy} onClick={() => void copy(text, successMessage)}>
      {label}
    </Button>
  );
}
