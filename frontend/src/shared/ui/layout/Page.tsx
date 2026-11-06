import type { FormEvent, ReactNode } from 'react';

interface PageProps {
  /** Usually a TitleBar. Does not scroll. */
  header: ReactNode;
  /** Sticky action bar at the bottom of the content box. */
  footer?: ReactNode;
  /** When set, the page is a <form> so a submit button in the footer submits it. */
  onSubmit?: (event: FormEvent<HTMLFormElement>) => void;
  /** false = the body does not scroll; children provide their own scrolling panes. */
  bodyScroll?: boolean;
  children: ReactNode;
}

/** Page inside the content box: fixed header, scrolling body, sticky footer. */
export function Page({ header, footer, onSubmit, bodyScroll = true, children }: PageProps) {
  const content = (
    <>
      <div className="page__head">{header}</div>
      <div className={`page__body ${bodyScroll ? '' : 'page__body--panes'}`}>{children}</div>
      {footer && <div className="page__footer">{footer}</div>}
    </>
  );
  return onSubmit ? (
    <form className="page" onSubmit={onSubmit} noValidate>
      {content}
    </form>
  ) : (
    <div className="page">{content}</div>
  );
}

/** Footer layout: hint text on the left, actions on the right. */
export function PageFooter({ hint, children }: { hint?: string; children: ReactNode }) {
  return (
    <>
      {hint && <span className="muted">{hint}</span>}
      <div className="page__footer-actions">{children}</div>
    </>
  );
}

/** Main column + sticky side column (stacks on narrow screens). */
export function TwoColumn({ side, children }: { side: ReactNode; children: ReactNode }) {
  return (
    <div className="two-col">
      <div className="two-col__main">{children}</div>
      <aside className="two-col__side">{side}</aside>
    </div>
  );
}
