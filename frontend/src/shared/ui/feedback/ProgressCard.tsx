import type { ReactNode } from 'react';
import type { LucideIcon } from 'lucide-react';
import { IconBadge } from '../display/IconBadge';
import { SegmentedProgress } from './SegmentedProgress';
import { Stepper, type StepperStep } from './Stepper';

interface ProgressCardProps {
  title: string;
  icon: LucideIcon;
  steps: readonly StepperStep[];
  activeIndex: number;
  /** Top-right value, e.g. an elapsed timer. */
  aside?: ReactNode;
  /** Small text under the steps, e.g. how long it usually takes. */
  note?: ReactNode;
}

/**
 * Live status of a multi-step task: pulsing icon, the current step as a subtitle, a segmented
 * bar and the full step list. Announced politely to screen readers as the step changes.
 */
export function ProgressCard({ title, icon, steps, activeIndex, aside, note }: ProgressCardProps) {
  const current = steps[Math.min(activeIndex, steps.length - 1)];
  return (
    <section className="progress-card">
      <div className="progress-card__head">
        <IconBadge icon={icon} size="lg" pulse />
        <div className="progress-card__titles">
          <h3 className="progress-card__title">{title}</h3>
          <p className="progress-card__current" aria-live="polite">
            {current?.title}
          </p>
        </div>
        {aside && <div className="progress-card__aside">{aside}</div>}
      </div>
      <SegmentedProgress total={steps.length} activeIndex={activeIndex} label={title} />
      <Stepper steps={steps} variant="progress" activeIndex={activeIndex} />
      {note && <p className="progress-card__note">{note}</p>}
    </section>
  );
}
