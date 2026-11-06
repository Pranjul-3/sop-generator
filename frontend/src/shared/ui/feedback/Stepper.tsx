import { Check, type LucideIcon } from 'lucide-react';
import { IconBadge } from '../display/IconBadge';
import { Spinner } from './Spinner';

export interface StepperStep {
  title: string;
  description?: string;
  /** Icon in the step marker (numbered variant). Falls back to the step number. */
  icon?: LucideIcon;
}

interface StepperProps {
  steps: readonly StepperStep[];
  /**
   * "numbered": static list (e.g. how it works); markers show the step icon or number.
   * "progress": steps before activeIndex are done, the active one spins, the rest wait.
   */
  variant?: 'numbered' | 'progress';
  activeIndex?: number;
  /** Draw a vertical line linking the markers (timeline look). */
  connector?: boolean;
}

export function Stepper({ steps, variant = 'numbered', activeIndex = 0, connector = true }: StepperProps) {
  return (
    <ol className={`stepper stepper--${variant} ${connector ? 'stepper--connected' : ''}`}>
      {steps.map((step, index) => {
        const state = variant === 'numbered' ? 'numbered' : index < activeIndex ? 'done' : index === activeIndex ? 'active' : 'todo';
        const Icon = step.icon;
        return (
          <li key={step.title} className={`stepper__step stepper__step--${state}`} aria-current={state === 'active' ? 'step' : undefined}>
            {state === 'numbered' && Icon ? (
              <IconBadge icon={Icon} />
            ) : (
            <span className="stepper__marker">
              {state === 'numbered' && index + 1}
              {state === 'done' && <Check size={13} />}
              {state === 'active' && <Spinner size={13} />}
            </span>
            )}
            <span className="stepper__text">
              <span className="stepper__title">{step.title}</span>
              {step.description && <span className="stepper__description">{step.description}</span>}
            </span>
          </li>
        );
      })}
    </ol>
  );
}
