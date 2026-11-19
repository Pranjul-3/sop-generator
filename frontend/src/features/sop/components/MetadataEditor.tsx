import { TEXT } from '../../../shared/config/constants';
import { TextInput } from '../../../shared/ui';
import type { Revision, Signatory, SopMetadata } from '../../../shared/types/sop';
import type { NameCheckStatus } from '../hooks/useNameCheck';
import { CategoryFields } from './CategoryFields';
import { ClassificationSelect } from './ClassificationSelect';
import { SopNameField } from './SopNameField';

/** The SOP name's check state and button, for editable SOPs. */
export interface NameCheckControl {
  status: NameCheckStatus;
  onCheck: () => void;
}

interface Props {
  metadata: SopMetadata;
  onChange: (metadata: SopMetadata) => void;
  /** Absent when the SOP is read-only. */
  nameCheck?: NameCheckControl;
}

const G = TEXT.generate;

/**
 * Document details: the document itself and its owner. The approval (approver, approval and
 * effective dates) is set by the server when the SOP is approved, and shown here once it is.
 */
export function MetadataEditor({ metadata, onChange, nameCheck }: Props) {
  const set = <K extends keyof SopMetadata>(key: K, value: SopMetadata[K]) => onChange({ ...metadata, [key]: value });
  const setOwner = (patch: Partial<Signatory>) => set('owner', { ...metadata.owner, ...patch });
  // The author belongs to the first revision-history row (the version this SOP was generated as).
  const firstRevision: Revision | undefined = metadata.revisions[0];
  const setAuthor = (author: string) =>
    firstRevision && set('revisions', [{ ...firstRevision, author }, ...metadata.revisions.slice(1)]);
  const approved = metadata.approver.date !== null;

  return (
    <div className="stack">
      <section className="form-group" aria-label={G.groupDocument}>
        <h4 className="form-group__title">{G.groupDocument}</h4>
        <div className="grid">
          {nameCheck ? (
            <SopNameField
              label={G.sopName}
              value={metadata.sopName}
              onChange={(v) => set('sopName', v)}
              status={nameCheck.status}
              onCheck={nameCheck.onCheck}
              uncheckedHint={TEXT.nameCheck.renameHint}
            />
          ) : (
            <TextInput label={G.sopName} allow="text" value={metadata.sopName} onChange={(v) => set('sopName', v)} required />
          )}
          <TextInput label={G.sopNumber} allow="digits" maxLength={10} value={metadata.sopNumber} onChange={(v) => set('sopNumber', v)} required />
          <TextInput label={G.clientName} allow="text" value={metadata.clientName} onChange={(v) => set('clientName', v)} required />
          <TextInput label={G.issue} allow="version" value={metadata.issue} onChange={(v) => set('issue', v)} required />
          <TextInput
            label={G.effectiveDate}
            type="date"
            value={metadata.effectiveDate ?? ''}
            disabled
            hint={approved ? undefined : TEXT.dates.effectiveSetOnApproval}
            onChange={() => undefined}
          />
          {firstRevision && (
            <TextInput label={G.author} tooltip={G.authorTooltip} allow="personName" value={firstRevision.author} onChange={setAuthor} />
          )}
          <ClassificationSelect value={metadata.classification} onChange={(v) => set('classification', v)} />
          <CategoryFields category={metadata.category} subcategory={metadata.subcategory} onChange={(value) => onChange({ ...metadata, ...value })} />
        </div>
      </section>

      <section className="form-group" aria-label={G.groupOwner}>
        <h4 className="form-group__title">{G.groupOwner}</h4>
        <div className="grid">
          <TextInput label={G.ownerName} allow="personName" value={metadata.owner.name} onChange={(name) => setOwner({ name })} />
          <TextInput label={G.ownerTitle} allow="text" value={metadata.owner.title} onChange={(title) => setOwner({ title })} />
          <TextInput label={G.ownerDate} type="date" value={metadata.owner.date ?? ''} onChange={(date) => setOwner({ date: date || null })} />
        </div>
      </section>

      {approved && (
        <section className="form-group" aria-label={G.groupApproval}>
          <h4 className="form-group__title">{G.groupApproval}</h4>
          <div className="grid">
            <TextInput label={G.approverName} value={metadata.approver.name} disabled onChange={() => undefined} />
            <TextInput label={G.approverTitle} value={metadata.approver.title} disabled onChange={() => undefined} />
            <TextInput label={G.approvalDate} type="date" value={metadata.approver.date ?? ''} disabled onChange={() => undefined} />
          </div>
        </section>
      )}
    </div>
  );
}
