import type { MouseEvent, ReactNode } from 'react';

/** Responsive grid of cards: as many columns as fit (min card width set in CSS). Use ItemCard inside. */
export function CardGrid({ children, busy = false }: { children: ReactNode; busy?: boolean }) {
  return (
    <ul className="card-grid" aria-busy={busy}>
      {children}
    </ul>
  );
}

interface ItemCardProps {
  /** Left of the title, e.g. an IconBadge. */
  icon?: ReactNode;
  /** Top-right buttons. */
  actions?: ReactNode;
  /** Usually a button or link that opens the item (up to two lines). */
  title: ReactNode;
  /** One line under the title (shortened to fit). */
  description?: ReactNode;
  /** Facts on the left of the bottom line (shortened to fit). */
  footerStart?: ReactNode;
  /** Facts on the right of the bottom line. */
  footerEnd?: ReactNode;
  /**
   * Mouse shortcut: clicking the card (not one of its buttons or links) calls this. Keep a real
   * button in `title` for keyboard users.
   */
  onOpen?: () => void;
}

const isInteractive = (target: EventTarget | null): boolean =>
  target instanceof Element && target.closest('button, a, input, [role="menu"], [role="menuitem"]') !== null;

/**
 * A compact card in a CardGrid: icon, title and one-line description side by side, actions
 * top-right, and one footer line. Sizes to its content; cards in the same grid row line up.
 */
export function ItemCard({ icon, actions, title, description, footerStart, footerEnd, onOpen }: ItemCardProps) {
  const handleClick = (event: MouseEvent<HTMLLIElement>) => {
    if (onOpen && !isInteractive(event.target)) {
      onOpen();
    }
  };
  return (
    <li className={`item-card ${onOpen ? 'item-card--clickable' : ''}`} onClick={handleClick}>
      <div className="item-card__head">
        {icon}
        <div className="item-card__text">
          <div className="item-card__title">{title}</div>
          {description && <div className="item-card__description">{description}</div>}
        </div>
        {actions && <div className="item-card__actions">{actions}</div>}
      </div>
      {(footerStart || footerEnd) && (
        <div className="item-card__footer">
          <div className="item-card__footer-start">{footerStart}</div>
          {footerEnd && <div className="item-card__footer-end">{footerEnd}</div>}
        </div>
      )}
    </li>
  );
}
