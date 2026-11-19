import { TEXT } from '../../../shared/config/constants';
import { TextInput } from '../../../shared/ui';
import type { Revision, Signatory, SopMetadata } from '../../../shared/types/sop';
import { CategoryFields } from './CategoryFields';
import { ClassificationSelect } from './ClassificationSelect';
import { dateErrors, dateLimits, effectiveLocked } from '../model/dateRules';

interface Props {
  metadata: SopMetadata;
  onChange: (metadata: SopMetadata) => void;
}

const G = TEXT.generate;

/** Document details in three groups: the document itself, its owner, and its approver. */
export function MetadataEditor({ metadata, onChange }: Props) {
  const set = <K extends keyof SopMetadata>(key: K, value: SopMetadata[K]) => onChange({ ...metadata, [key]: value });
  const setSignatory = (key: 'owner' | 'approver', patch: Partial<Signatory>) => set(key, { ...metadata[key], ...patch });
  // The author belongs to the first revision-history row (the version this SOP was generated as).
  const firstRevision: Revision | undefined = metadata.revisions[0];
  const dates = { owner: metadata.owner.date, approval: metadata.approver.date, effective: metadata.effectiveDate };
  const limits = dateLimits(dates);
  // Saved dates may already be in the past; only the order is checked here.
  const problems = dateErrors(dates, true);
  const setAuthor = (author: string) =>
    firstRevision && set('revisions', [{ ...firstRevision, author }, ...metadata.revisions.slice(1)]);

  return (
    <div className="stack">
      <section className="form-group" aria-label={G.groupDocument}>
        <h4 className="form-group__title">{G.groupDocument}</h4>
        <div className="grid">
          <TextInput label={G.sopName} allow="text" value={metadata.sopName} onChange={(v) => set('sopName', v)} required />
          <TextInput label={G.sopNumber} allow="digits" maxLength={10} value={metadata.sopNumber} onChange={(v) => set('sopNumber', v)} required />
          <TextInput label={G.clientName} allow="text" value={metadata.clientName} onChange={(v) => set('clientName', v)} required />
          <TextInput label={G.issue} allow="version" value={metadata.issue} onChange={(v) => set('issue', v)} required />
          <TextInput
            label={G.effectiveDate}
            type="date"
            value={metadata.effectiveDate ?? ''}
            min={limits.effective.min}
            disabled={effectiveLocked(dates)}
            hint={effectiveLocked(dates) ? TEXT.dates.effectiveLockedHint : undefined}
            error={problems.effective}
            onChange={(v) => set('effectiveDate', v || null)}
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
          <TextInput label={G.ownerName} allow="personName" value={metadata.owner.name} onChange={(name) => setSignatory('owner', { name })} />
          <TextInput label={G.ownerTitle} allow="text" value={metadata.owner.title} onChange={(title) => setSignatory('owner', { title })} />
          <TextInput
            label={G.ownerDate}
            type="date"
            value={metadata.owner.date ?? ''}
            min={limits.owner.min}
            max={limits.owner.max}
            error={problems.owner}
            onChange={(date) => setSignatory('owner', { date: date || null })}
          />
        </div>
      </section>

      <section className="form-group" aria-label={G.groupApprover}>
        <h4 className="form-group__title">{G.groupApprover}</h4>
        <div className="grid">
          <TextInput label={G.approverName} allow="personName" value={metadata.approver.name} onChange={(name) => setSignatory('approver', { name })} />
          <TextInput label={G.approverTitle} allow="text" value={metadata.approver.title} onChange={(title) => setSignatory('approver', { title })} />
          <TextInput
            label={G.approverDate}
            type="date"
            value={metadata.approver.date ?? ''}
            min={limits.approval.min}
            error={problems.approval}
            onChange={(date) =>
              // Clearing the approval date also clears the effective date (not approved = not effective).
              onChange({ ...metadata, approver: { ...metadata.approver, date: date || null }, ...(date ? {} : { effectiveDate: null }) })
            }
          />
        </div>
      </section>
    </div>
  );
}
