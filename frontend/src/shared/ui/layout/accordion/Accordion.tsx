import type { ReactNode } from 'react';
import { Check, ChevronDown, type LucideIcon } from 'lucide-react';
import { IconBadge } from '../../display/IconBadge';
import { InfoTip } from '../../feedback/InfoTip';
import { useAccordion } from './useAccordion';

export interface AccordionProps {
  title: string;
  /** DOM id, e.g. for "jump to section" links (see revealAccordion). */
  id?: string;
  /** Muted text after the title, e.g. "Optional". */
  hint?: string;
  /** Icon tile before the title. Turns into a green check when `complete`. */
  icon?: LucideIcon;
  /** One line under the title saying what the section is for. */
  description?: string;
  /** Marks the section as done (green icon tile). */
  complete?: boolean;
  /** Help text in an "i" tooltip next to the title. Hovering or clicking it never toggles the section. */
  tooltip?: string;
  /** Right-side header content (counts, status chips). Clicking it toggles like the rest of the header. */
  aside?: ReactNode;
  defaultOpen?: boolean;
  /** Brand-tinted border, for the section that needs attention first. */
  highlight?: boolean;
  children: ReactNode;
}

/**
 * Collapsible section. The whole header row toggles on click; the keyboard toggle is the title
 * button. The info tooltip sits outside that button, so it is not nested interactive content.
 */
export function Accordion({ title, id, hint, icon, description, complete = false, tooltip, aside, defaultOpen = false, highlight = false, children }: AccordionProps) {
  const { open, toggle, bodyId } = useAccordion(defaultOpen);

  return (
    <section
      id={id}
      className={`accordion ${highlight ? 'accordion--highlight' : ''} ${icon ? 'accordion--rich' : ''} ${open ? 'accordion--open' : ''}`}
    >
      <div
        className="accordion__head"
        data-open={open || undefined}
        onClick={(event) => {
          // :disabled also covers a toggle disabled by a surrounding <fieldset disabled>.
          if (!event.currentTarget.querySelector('.accordion__toggle')?.matches(':disabled')) {
            toggle();
          }
        }}
      >
        {icon && <IconBadge icon={complete ? Check : icon} tone={complete ? 'success' : open ? 'brand' : 'neutral'} />}
        <button
          type="button"
          className="accordion__toggle"
          aria-expanded={open}
          aria-controls={bodyId}
          onClick={(event) => {
            event.stopPropagation();
            toggle();
          }}
        >
          <span className="accordion__titles">
            <span className="accordion__title">
              {title}
              {hint && <span className="accordion__hint">· {hint}</span>}
            </span>
            {description && <span className="accordion__description">{description}</span>}
          </span>
        </button>
        {tooltip && <InfoTip text={tooltip} />}
        <span className="accordion__spacer" />
        {aside}
        <ChevronDown size={18} className="accordion__chevron" aria-hidden="true" />
      </div>
      {open && (
        <div id={bodyId} className="accordion__body">
          {children}
        </div>
      )}
    </section>
  );
}
