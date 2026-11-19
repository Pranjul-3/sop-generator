import type { ChipTone } from '../ui';
import type { SopStatus } from '../types/sop';

/** Colour of each SOP status chip. */
export const STATUS_TONE: Record<SopStatus, ChipTone> = {
  DRAFT: 'neutral',
  SUBMITTED: 'warning',
  REJECTED: 'danger',
  APPROVED: 'success',
};

/** A status, or every status. */
export type StatusFilter = SopStatus | 'ALL';

/** Status tabs on the owner's own list ("Mine"), in order. The first one is selected at start. */
export const OWNER_STATUS_FILTERS: readonly StatusFilter[] = ['ALL', 'DRAFT', 'SUBMITTED', 'REJECTED', 'APPROVED'];

/** Status tabs on the approver's list, in order. The first one is selected at start. */
export const APPROVER_STATUS_FILTERS: readonly StatusFilter[] = ['SUBMITTED', 'REJECTED', 'APPROVED', 'ALL'];
