import type { SopMetadataInput } from '../../../shared/types/sop';

const today = (): string => {
  const now = new Date();
  const pad = (n: number) => String(n).padStart(2, '0');
  return `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())}`;
};

export const createEmptyMetadataInput = (): SopMetadataInput => ({
  sopName: '',
  sopNumber: '',
  clientName: '',
  issue: '1.0',
  effectiveDate: today(),
  classification: 'C1-Restricted - Internal',
  ownerName: '',
  ownerTitle: '',
  approverName: '',
  approverTitle: '',
  author: '',
});
