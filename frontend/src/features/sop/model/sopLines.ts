import { TEXT } from '../../../shared/config/constants';
import type { SopDocument } from '../../../shared/types/sop';
import { SIMPLE_AFTER_PROCEDURE, SIMPLE_BEFORE_PROCEDURE } from '../components/sopSections';

/**
 * The "lines" review comments can point at: a whole section ("purpose"), or one item in it, as
 * an anchor "section:index" (two indexes for nested lists, e.g. "procedure:<group>:<step>").
 * Keep the anchor format in step with the server (CommentRequests.ANCHOR).
 */
export interface SopLine {
  anchor: string;
  /** Short position label, e.g. "Line 3" or "Step 1.2". */
  position: string;
  /** The line's text (stored with the comment as a quote). */
  text: string;
}

const S = TEXT.editor.sections;
const C = TEXT.comments;

/** Section key -> title, for every section a comment can be on. */
export const COMMENT_SECTIONS: ReadonlyArray<[string, string]> = [
  ['metadata', S.metadata],
  ['purpose', S.purpose],
  ['scope', S.scope],
  ['definitions', S.definitions],
  ['responsibilities', S.responsibilities],
  ...SIMPLE_BEFORE_PROCEDURE,
  ['procedure', S.procedure],
  ...SIMPLE_AFTER_PROCEDURE,
  ['metrics', S.metrics],
  ['forms', S.forms],
  ['references', S.references],
];

const sectionTitle = (key: string): string => COMMENT_SECTIONS.find(([k]) => k === key)?.[1] ?? key;

const list = (key: string, items: readonly string[]): SopLine[] =>
  items.map((text, i) => ({ anchor: `${key}:${i}`, position: C.line(i + 1), text }));

/** Every line of one section (without the whole-section entry). */
export function sectionLines(document: SopDocument, key: string): SopLine[] {
  const { content } = document;
  switch (key) {
    case 'metadata':
      return [];
    case 'scope':
      return [
        ...content.scope.appliesTo.map((text, i) => ({ anchor: `scope:0:${i}`, position: C.scopeApplies(i + 1), text })),
        ...content.scope.doesNotApplyTo.map((text, i) => ({ anchor: `scope:1:${i}`, position: C.scopeNotApplies(i + 1), text })),
      ];
    case 'definitions':
      return content.definitions.map((d, i) => ({ anchor: `definitions:${i}`, position: C.line(i + 1), text: `${d.term}: ${d.definition}` }));
    case 'responsibilities':
      return content.responsibilities.map((r, i) => ({ anchor: `responsibilities:${i}`, position: C.line(i + 1), text: r.role }));
    case 'procedure':
      return content.procedure.flatMap((group, g) =>
        group.steps.map((step, i) => ({ anchor: `procedure:${g}:${i}`, position: C.step(g + 1, i + 1), text: step.text })),
      );
    case 'metrics':
      return content.metrics.map((m, i) => ({ anchor: `metrics:${i}`, position: C.line(i + 1), text: `${m.kpi} (${m.frequency})` }));
    case 'references':
      return content.references.map((r, i) => ({ anchor: `references:${i}`, position: C.line(i + 1), text: r.title }));
    case 'purpose':
    case 'forms':
      return list(key, content[key]);
    default: {
      const simple = [...SIMPLE_BEFORE_PROCEDURE, ...SIMPLE_AFTER_PROCEDURE].find(([k]) => k === key);
      return simple ? list(simple[0], content[simple[0]]) : [];
    }
  }
}

/** The section key of an anchor ("procedure:0:2" -> "procedure"). */
export const anchorSection = (anchor: string): string => anchor.split(':')[0] ?? anchor;

/** Where an anchor points, for thread headings, e.g. "Procedure · Step 1.3". */
export function anchorLabel(document: SopDocument, anchor: string): string {
  const key = anchorSection(anchor);
  const line = sectionLines(document, key).find((l) => l.anchor === anchor);
  const title = sectionTitle(key);
  return anchor === key ? C.wholeSection(title) : line ? `${title} · ${line.position}` : title;
}
