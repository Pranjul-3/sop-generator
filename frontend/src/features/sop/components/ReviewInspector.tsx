import { useId, useState } from 'react';
import { CircleCheck, ExternalLink, ShieldCheck, TriangleAlert } from 'lucide-react';
import { TEXT } from '../../../shared/config/constants';
import { EmptyState, SegmentedControl, revealAccordion, type SegmentedItem } from '../../../shared/ui';
import type { LearnSearchHit, SopContent } from '../../../shared/types/sop';
import { SectionCount } from './SectionCount';
import { sectionDomId, sectionSummaries } from './sopSections';

type InspectorTab = 'outline' | 'sources' | 'checks';

interface Props {
  content: SopContent;
  sources: readonly LearnSearchHit[];
  warnings: readonly string[];
  /** DOM id of the section currently in view (scroll-spy). */
  activeSectionId: string | null;
}

const hostOf = (url: string): string => {
  try {
    return new URL(url).hostname.replace(/^www\./, '');
  } catch {
    return url;
  }
};

/** Side inspector: outline, sources and checks, always visible next to the editor. */
export function ReviewInspector({ content, sources, warnings, activeSectionId }: Props) {
  const idPrefix = useId();
  const [tab, setTab] = useState<InspectorTab>(warnings.length > 0 ? 'checks' : 'outline');
  const R = TEXT.reviewPage;
  const sections = sectionSummaries(content);

  const tabs: SegmentedItem<InspectorTab>[] = [
    { value: 'outline', label: R.tabOutline, badge: sections.length },
    { value: 'sources', label: R.tabSources, badge: sources.length },
    {
      value: 'checks',
      label: R.tabChecks,
      badge: warnings.length > 0 ? <span className="segmented__warn">{warnings.length}</span> : <CircleCheck size={13} className="segmented__ok" aria-hidden="true" />,
    },
  ];

  return (
    <section className="inspector" aria-label={R.inspectorLabel}>
      <div className="inspector__tabs">
        <SegmentedControl items={tabs} value={tab} onChange={setTab} ariaLabel={R.inspectorLabel} idPrefix={idPrefix} />
      </div>

      <div className="inspector__body" role="tabpanel" id={`${idPrefix}-panel-${tab}`} aria-labelledby={`${idPrefix}-tab-${tab}`}>
        {tab === 'outline' && (
          <ol className="outline">
            {sections.map((section, index) => {
              const id = sectionDomId(section.key);
              const active = id === activeSectionId;
              return (
                <li key={section.key}>
                  <button
                    type="button"
                    className={`outline__item ${active ? 'outline__item--active' : ''}`}
                    aria-current={active ? 'location' : undefined}
                    onClick={() => revealAccordion(id)}
                  >
                    <span className="outline__index">{index + 1}</span>
                    <span className="outline__title">{section.title}</span>
                    <SectionCount count={section.count} />
                  </button>
                </li>
              );
            })}
          </ol>
        )}

        {tab === 'sources' && (
          <div className="stack">
            <p className="muted">{R.sourcesIntro}</p>
            <ul className="source-list">
              {sources.map((source, index) => (
                <li key={source.url}>
                  <a className="source-card" href={source.url} target="_blank" rel="noreferrer" title={R.openSource}>
                    <span className="source-card__index">{index + 1}</span>
                    <span className="source-card__text">
                      <span className="source-card__title">{source.title}</span>
                      <span className="source-card__host">{hostOf(source.url)}</span>
                    </span>
                    <ExternalLink size={14} className="source-card__icon" aria-hidden="true" />
                  </a>
                </li>
              ))}
            </ul>
          </div>
        )}

        {tab === 'checks' &&
          (warnings.length === 0 ? (
            <EmptyState icon={ShieldCheck} title={R.checksClean} text={R.checksCleanText} />
          ) : (
            <div className="stack">
              <p className="muted">{R.checksIntro}</p>
              <ul className="check-list">
                {warnings.map((warning) => (
                  <li key={warning} className="check-list__item">
                    <TriangleAlert size={15} className="check-list__icon" aria-hidden="true" />
                    <span>{warning}</span>
                  </li>
                ))}
              </ul>
            </div>
          ))}
      </div>
    </section>
  );
}
