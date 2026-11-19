/** Where a field's label is shown. */
export type LabelPosition = 'border' | 'top' | 'hidden';

export const FORM_CONFIG = {
  /** Default label position for TextInput / TextArea. */
  defaultLabelPosition: 'border' as LabelPosition,
  /** Same limit as the server. */
  sopNameMaxLength: 200,
} as const;
