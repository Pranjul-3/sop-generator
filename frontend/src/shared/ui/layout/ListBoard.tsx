import type { ReactNode } from 'react';

interface ListBoardProps {
  /** Toolbar across the top (search, filters, counts). */
  head?: ReactNode;
  /** Paging or summary along the bottom. */
  footer?: ReactNode;
  /** Details of the selected item, shown beside the list (over it on phones). */
  aside?: ReactNode;
  children: ReactNode;
}

/**
 * One card holding a list: toolbar, a scrolling body, a footer, and an optional details panel
 * beside the body. Only the body scrolls; the toolbar and footer stay in place.
 */
export function ListBoard({ head, footer, aside, children }: ListBoardProps) {
  return (
    <section className={`list-board ${aside ? 'list-board--with-aside' : ''}`}>
      {head && <div className="list-board__head">{head}</div>}
      <div className="list-board__main">
        <div className="list-board__body">{children}</div>
        {aside && <div className="list-board__aside">{aside}</div>}
      </div>
      {footer && <div className="list-board__footer">{footer}</div>}
    </section>
  );
}
