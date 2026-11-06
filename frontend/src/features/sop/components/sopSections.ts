import { TEXT } from '../../../shared/config/constants';
import type { SopContent, StringListKey } from '../../../shared/types/sop';

const S = TEXT.editor.sections;

export const sectionDomId = (key: string): string => `sop-section-${key}`;

export const SIMPLE_BEFORE_PROCEDURE: ReadonlyArray<[StringListKey, string]> = [
  ['healthSafety', S.healthSafety],
  ['equipment', S.equipment],
  ['training', S.training],
  ['access', S.access],
  ['timeframe', S.timeframe],
];

export const SIMPLE_AFTER_PROCEDURE: ReadonlyArray<[StringListKey, string]> = [
  ['qualityControl', S.qualityControl],
  ['deviations', S.deviations],
];

export interface SectionSummary {
  key: string;
  title: string;
  count?: number;
}

/** All editor sections in template order, with item counts (for the section index). */
export function sectionSummaries(content: SopContent): SectionSummary[] {
  return [
    { key: 'metadata', title: S.metadata },
    { key: 'purpose', title: S.purpose, count: content.purpose.length },
    { key: 'scope', title: S.scope, count: content.scope.appliesTo.length },
    { key: 'definitions', title: S.definitions, count: content.definitions.length },
    { key: 'responsibilities', title: S.responsibilities, count: content.responsibilities.length },
    ...SIMPLE_BEFORE_PROCEDURE.map(([key, title]) => ({ key, title, count: content[key].length })),
    { key: 'procedure', title: S.procedure, count: content.procedure.reduce((n, p) => n + p.steps.length, 0) },
    ...SIMPLE_AFTER_PROCEDURE.map(([key, title]) => ({ key, title, count: content[key].length })),
    { key: 'metrics', title: S.metrics, count: content.metrics.length },
    { key: 'forms', title: S.forms, count: content.forms.length },
    { key: 'references', title: S.references, count: content.references.length },
  ];
}
