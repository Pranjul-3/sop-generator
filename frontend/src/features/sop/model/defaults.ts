import { todayIso } from './dateRules';
import { DEFAULT_CLASSIFICATION } from '../../../shared/config/classification.config';
import type { SopMetadataInput } from '../../../shared/types/sop';

export const createEmptyMetadataInput = (): SopMetadataInput => ({
  sopName: '',
  sopNumber: '',
  clientName: '',
  issue: '1.0',
  // Empty: the backend uses the approval date, or today (see SopDates).
  effectiveDate: null,
  classification: DEFAULT_CLASSIFICATION,
  ownerName: '',
  ownerTitle: '',
  approverName: '',
  approverTitle: '',
  author: '',
  // Owner date starts as today; approval and effective dates start empty.
  ownerDate: todayIso(),
  approverDate: null,
  category: '',
  subcategory: '',
});
