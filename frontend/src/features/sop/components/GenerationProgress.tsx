import { Clock, Sparkles } from 'lucide-react';
import { APP_CONFIG } from '../../../shared/config/app.config';
import { TEXT } from '../../../shared/config/constants';
import { formatElapsed } from '../../../shared/lib/time';
import { ProgressCard } from '../../../shared/ui';

const STEPS = TEXT.generate.progressSteps.map((title) => ({ title }));

/** Live progress while the SOP is generated. Step timing is approximate. */
export function GenerationProgress({ elapsedSeconds }: { elapsedSeconds: number }) {
  const starts: readonly number[] = APP_CONFIG.progressStepStartSeconds;
  const current = starts.reduce<number>((active, start, index) => (elapsedSeconds >= start ? index : active), 0);

  return (
    <ProgressCard
      title={TEXT.generate.progressHeading}
      icon={Sparkles}
      steps={STEPS}
      activeIndex={current}
      aside={<span aria-label={TEXT.generate.elapsedLabel}>{formatElapsed(elapsedSeconds)}</span>}
      note={
        <>
          <Clock size={14} aria-hidden="true" /> {TEXT.generate.progressNote}
        </>
      }
    />
  );
}
