import { Plus, Trash2 } from 'lucide-react';
import { TEXT } from '../../../shared/config/constants';
import { Button, IconButton, LinesField, TextArea, TextInput, useReadOnly } from '../../../shared/ui';
import type { ProcedureSection, ProcedureStep } from '../../../shared/types/sop';
import { removeAt, replaceAt } from '../model/listOps';

const emptyStep = (): ProcedureStep => ({ text: '', substeps: [], caution: null });

interface Props {
  sections: readonly ProcedureSection[];
  onChange: (sections: ProcedureSection[]) => void;
}

export function ProcedureEditor({ sections, onChange }: Props) {
  const readOnly = useReadOnly();
  const updateSection = (index: number, section: ProcedureSection) => onChange(replaceAt(sections, index, section));

  return (
    <div className="stack">
      {sections.map((section, sIndex) => (
        <div className="card" key={sIndex}>
          <div className="card__header">
            <TextInput
              label={`${sIndex + 1}. ${TEXT.editor.phaseTitle}`}
              value={section.title}
              onChange={(title) => updateSection(sIndex, { ...section, title })}
            />
            {!readOnly && <IconButton icon={Trash2} label={TEXT.editor.remove} variant="danger" showTooltip onClick={() => onChange(removeAt(sections, sIndex))} />}
          </div>

          {section.steps.map((step, stepIndex) => {
            const updateStep = (next: ProcedureStep) =>
              updateSection(sIndex, { ...section, steps: replaceAt(section.steps, stepIndex, next) });
            return (
              <div className="step" key={stepIndex}>
                <div className="card__header">
                  <TextArea
                    label={`${TEXT.editor.stepText} ${sIndex + 1}.${stepIndex + 1}`}
                    value={step.text}
                    rows={2}
                    onChange={(text) => updateStep({ ...step, text })}
                  />
                  {!readOnly && <IconButton
                    icon={Trash2}
                    label={TEXT.editor.remove}
                    variant="danger"
                    showTooltip
                    onClick={() => updateSection(sIndex, { ...section, steps: removeAt(section.steps, stepIndex) })}
                  />}
                </div>
                <LinesField label={TEXT.editor.substeps} items={step.substeps} onChange={(substeps) => updateStep({ ...step, substeps })} />
                <TextInput
                  label={TEXT.editor.caution}
                  value={step.caution ?? ''}
                  onChange={(caution) => updateStep({ ...step, caution: caution.trim() ? caution : null })}
                />
              </div>
            );
          })}

          {!readOnly && (<Button variant="ghost" size="sm" icon={Plus} onClick={() => updateSection(sIndex, { ...section, steps: [...section.steps, emptyStep()] })}>
            {TEXT.editor.addStep}
          </Button>)}
        </div>
      ))}
      {!readOnly && (<Button variant="ghost" size="sm" icon={Plus} onClick={() => onChange([...sections, { title: '', steps: [emptyStep()] }])}>
        {TEXT.editor.addPhase}
      </Button>)}
    </div>
  );
}
