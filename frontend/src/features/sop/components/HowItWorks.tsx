import { Clock, Download, PenLine, Search, Sparkles, type LucideIcon } from 'lucide-react';
import { TEXT } from '../../../shared/config/constants';
import { Panel, Stepper } from '../../../shared/ui';

const STEP_ICONS: readonly LucideIcon[] = [Search, Sparkles, PenLine, Download];

const STEPS = TEXT.generatePage.how.map((step, index) => ({
  title: step.title,
  description: step.body,
  icon: STEP_ICONS[index],
}));

export function HowItWorks() {
  return (
    <Panel title={TEXT.generatePage.howTitle}>
      <Stepper steps={STEPS} />
      <p className="panel__note">
        <Clock size={14} aria-hidden="true" /> {TEXT.generatePage.howNote}
      </p>
    </Panel>
  );
}
