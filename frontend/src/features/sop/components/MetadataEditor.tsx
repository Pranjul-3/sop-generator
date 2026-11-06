import { TEXT } from '../../../shared/config/constants';
import { TextInput } from '../../../shared/ui';
import type { Signatory, SopMetadata } from '../../../shared/types/sop';

interface Props {
  metadata: SopMetadata;
  onChange: (metadata: SopMetadata) => void;
}

export function MetadataEditor({ metadata, onChange }: Props) {
  const set = <K extends keyof SopMetadata>(key: K, value: SopMetadata[K]) => onChange({ ...metadata, [key]: value });
  const setSignatory = (key: 'owner' | 'approver', patch: Partial<Signatory>) => set(key, { ...metadata[key], ...patch });

  return (
    <div className="grid">
      <TextInput label={TEXT.generate.sopName} allow="text" value={metadata.sopName} onChange={(v) => set('sopName', v)} required />
      <TextInput label={TEXT.generate.sopNumber} allow="digits" maxLength={10} value={metadata.sopNumber} onChange={(v) => set('sopNumber', v)} required />
      <TextInput label={TEXT.generate.clientName} allow="text" value={metadata.clientName} onChange={(v) => set('clientName', v)} required />
      <TextInput label={TEXT.generate.issue} allow="version" value={metadata.issue} onChange={(v) => set('issue', v)} required />
      <TextInput label={TEXT.generate.effectiveDate} type="date" value={metadata.effectiveDate} onChange={(v) => set('effectiveDate', v)} required />
      <TextInput label={TEXT.generate.classification} allow="text" value={metadata.classification} onChange={(v) => set('classification', v)} required />
      <TextInput label={TEXT.generate.ownerName} allow="personName" value={metadata.owner.name} onChange={(name) => setSignatory('owner', { name })} />
      <TextInput label={TEXT.generate.ownerTitle} allow="text" value={metadata.owner.title} onChange={(title) => setSignatory('owner', { title })} />
      <TextInput label={TEXT.generate.approverName} allow="personName" value={metadata.approver.name} onChange={(name) => setSignatory('approver', { name })} />
      <TextInput label={TEXT.generate.approverTitle} allow="text" value={metadata.approver.title} onChange={(title) => setSignatory('approver', { title })} />
    </div>
  );
}
