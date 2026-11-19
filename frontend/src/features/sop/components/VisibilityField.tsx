import { Globe, Lock } from 'lucide-react';
import { TEXT } from '../../../shared/config/constants';
import { ToggleGroup, type ToggleOption } from '../../../shared/ui';
import type { Visibility } from '../../../shared/types/sop';

const OPTIONS: readonly ToggleOption<Visibility>[] = [
  { value: 'PRIVATE', label: TEXT.visibility.private, icon: Lock },
  { value: 'PUBLIC', label: TEXT.visibility.public, icon: Globe },
];

interface Props {
  value: Visibility;
  onChange: (value: Visibility) => void;
  /** The SOP's owner is an admin (an admin's public SOP is shared with admins only). */
  ownerIsAdmin: boolean;
  disabled?: boolean;
  /** "field": labelled, with the explanation underneath (forms). "compact": switch only; explanation as tooltip. */
  variant?: 'field' | 'compact';
}

/** Private / Public switch with a sentence saying exactly who can see the SOP. */
export function VisibilityField({ value, onChange, ownerIsAdmin, disabled, variant = 'field' }: Props) {
  const explanation = TEXT.visibility.explain(value, ownerIsAdmin);
  if (variant === 'compact') {
    return (
      <span className="visibility-field visibility-field--compact" title={explanation}>
        <ToggleGroup options={OPTIONS} value={value} onChange={onChange} ariaLabel={`${TEXT.visibility.label}: ${explanation}`} disabled={disabled} />
      </span>
    );
  }
  return (
    <div className="visibility-field">
      <span className="visibility-field__label">{TEXT.visibility.label}</span>
      <ToggleGroup options={OPTIONS} value={value} onChange={onChange} ariaLabel={TEXT.visibility.label} disabled={disabled} />
      <p className={`visibility-field__explain visibility-field__explain--${value.toLowerCase()}`} aria-live="polite">
        {value === 'PRIVATE' ? <Lock size={13} aria-hidden="true" /> : <Globe size={13} aria-hidden="true" />}
        {explanation}
      </p>
    </div>
  );
}
