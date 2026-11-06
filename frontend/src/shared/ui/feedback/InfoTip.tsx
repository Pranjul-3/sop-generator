import type { KeyboardEvent, MouseEvent } from 'react';
import { Info } from 'lucide-react';
import { TEXT } from '../../config/constants';
import { Tooltip } from './tooltip/Tooltip';
import type { TooltipPlacement } from './tooltip/useTooltip';

/** Stops clicks and Enter/Space on the icon from reaching parents (e.g. an accordion header). */
const stop = (event: MouseEvent | KeyboardEvent) => {
  if ('key' in event && event.key !== 'Enter' && event.key !== ' ') {
    return;
  }
  event.stopPropagation();
};

/** Small "i" icon that shows help text on hover/focus. Never triggers the element it sits in. */
export function InfoTip({ text, placement }: { text: string; placement?: TooltipPlacement }) {
  return (
    <span className="info-tip-wrap" onClick={stop} onKeyDown={stop}>
      <Tooltip text={text} placement={placement}>
        <Info size={15} className="info-tip" aria-label={TEXT.ui.moreInfo} />
      </Tooltip>
    </span>
  );
}
