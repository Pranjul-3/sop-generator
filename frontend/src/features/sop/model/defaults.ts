import { todayIso } from './dateRules';
import { DEFAULT_CLASSIFICATION } from '../../../shared/config/classification.config';
import type { SopMetadataInput } from '../../../shared/types/sop';

export const createEmptyMetadataInput = (): SopMetadataInput => ({
  sopName: '',
  sopNumber: '',
  clientName: '',
  issue: '1.0',
  classification: DEFAULT_CLASSIFICATION,
  ownerName: '',
  ownerTitle: '',
  author: '',
  // The owner date starts as today; the approval details are added when the SOP is approved.
  ownerDate: todayIso(),
  category: '',
  subcategory: '',
});
