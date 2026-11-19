import { TEXT } from '../../../shared/config/constants';
import { Accordion, LinesField } from '../../../shared/ui';
import type { Definition, Metric, Reference, SopContent, SopDocument, StringListKey } from '../../../shared/types/sop';
import { MetadataEditor, type NameCheckControl } from './MetadataEditor';
import { ProcedureEditor } from './ProcedureEditor';
import { ResponsibilitiesEditor } from './ResponsibilitiesEditor';
import { RowListEditor } from './RowListEditor';
import { SectionAside } from './comments/SectionAside';
import { SIMPLE_AFTER_PROCEDURE, SIMPLE_BEFORE_PROCEDURE, sectionDomId } from './sopSections';

const S = TEXT.editor.sections;

interface Props {
  document: SopDocument;
  onChange: (document: SopDocument) => void;
  /** Renaming needs a name check (editable SOPs only). */
  nameCheck?: NameCheckControl;
}

/** Every SOP section as an accordion, in template order. */
export function SopEditor({ document, onChange, nameCheck }: Props) {
  const { content } = document;
  const setContent = <K extends keyof SopContent>(key: K, value: SopContent[K]) =>
    onChange({ ...document, content: { ...content, [key]: value } });

  const simpleSection = ([key, title]: [StringListKey, string]) => (
    <Accordion key={key} id={sectionDomId(key)} title={title} aside={<SectionAside sectionKey={key} title={title} count={content[key].length} />}>
      <LinesField label={TEXT.editor.onePerLine} items={content[key]} onChange={(items) => setContent(key, items)} />
    </Accordion>
  );

  return (
    <div className="stack">
      <Accordion id={sectionDomId('metadata')} title={S.metadata} defaultOpen highlight aside={<SectionAside sectionKey="metadata" title={S.metadata} />}>
        <MetadataEditor metadata={document.metadata} nameCheck={nameCheck} onChange={(metadata) => onChange({ ...document, metadata })} />
      </Accordion>

      <Accordion id={sectionDomId('purpose')} title={S.purpose} aside={<SectionAside sectionKey="purpose" title={S.purpose} count={content.purpose.length} />}>
        <LinesField label={TEXT.editor.onePerLine} items={content.purpose} onChange={(v) => setContent('purpose', v)} />
      </Accordion>

      <Accordion id={sectionDomId('scope')} title={S.scope} aside={<SectionAside sectionKey="scope" title={S.scope} count={content.scope.appliesTo.length} />}>
        <LinesField label={S.scopeApplies} items={content.scope.appliesTo} onChange={(appliesTo) => setContent('scope', { ...content.scope, appliesTo })} />
        <LinesField
          label={S.scopeNotApplies}
          items={content.scope.doesNotApplyTo}
          onChange={(doesNotApplyTo) => setContent('scope', { ...content.scope, doesNotApplyTo })}
        />
      </Accordion>

      <Accordion id={sectionDomId('definitions')} title={S.definitions} aside={<SectionAside sectionKey="definitions" title={S.definitions} count={content.definitions.length} />}>
        <RowListEditor<Definition>
          rows={content.definitions}
          columns={[{ key: 'term', label: TEXT.editor.term }, { key: 'definition', label: TEXT.editor.definition }]}
          emptyRow={() => ({ term: '', definition: '' })}
          onChange={(rows) => setContent('definitions', rows)}
        />
      </Accordion>

      <Accordion id={sectionDomId('responsibilities')} title={S.responsibilities} aside={<SectionAside sectionKey="responsibilities" title={S.responsibilities} count={content.responsibilities.length} />}>
        <ResponsibilitiesEditor items={content.responsibilities} onChange={(v) => setContent('responsibilities', v)} />
      </Accordion>

      {SIMPLE_BEFORE_PROCEDURE.map(simpleSection)}

      <Accordion
        id={sectionDomId('procedure')}
        title={S.procedure}
        defaultOpen
        aside={<SectionAside sectionKey="procedure" title={S.procedure} count={content.procedure.reduce((n, p) => n + p.steps.length, 0)} />}
      >
        <ProcedureEditor sections={content.procedure} onChange={(v) => setContent('procedure', v)} />
      </Accordion>

      {SIMPLE_AFTER_PROCEDURE.map(simpleSection)}

      <Accordion id={sectionDomId('metrics')} title={S.metrics} aside={<SectionAside sectionKey="metrics" title={S.metrics} count={content.metrics.length} />}>
        <RowListEditor<Metric>
          rows={content.metrics}
          columns={[{ key: 'kpi', label: TEXT.editor.kpi }, { key: 'frequency', label: TEXT.editor.frequency }]}
          emptyRow={() => ({ kpi: '', frequency: '' })}
          onChange={(rows) => setContent('metrics', rows)}
        />
      </Accordion>

      <Accordion id={sectionDomId('forms')} title={S.forms} aside={<SectionAside sectionKey="forms" title={S.forms} count={content.forms.length} />}>
        <LinesField label={TEXT.editor.onePerLine} items={content.forms} onChange={(v) => setContent('forms', v)} />
      </Accordion>

      <Accordion id={sectionDomId('references')} title={S.references} aside={<SectionAside sectionKey="references" title={S.references} count={content.references.length} />}>
        <RowListEditor<Reference>
          rows={content.references}
          columns={[{ key: 'title', label: TEXT.editor.referenceTitle }, { key: 'url', label: TEXT.editor.referenceUrl }]}
          emptyRow={() => ({ title: '', url: '' })}
          onChange={(rows) => setContent('references', rows)}
        />
      </Accordion>
    </div>
  );
}
