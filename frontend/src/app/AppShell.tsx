import type { ReactNode } from 'react';
import { UserMenu } from '../shared/auth/UserMenu';
import { TEXT } from '../shared/config/constants';
import { Logo, PillNav, type PillNavItem } from '../shared/ui';

export type NavItem<T extends string> = PillNavItem<T>;

interface AppShellProps<T extends string> {
  /** Sections shown as tabs in the top bar. */
  navItems: readonly NavItem<T>[];
  active: T;
  onNavigate: (value: T) => void;
  children: ReactNode;
}

/** Top bar (brand, section tabs, account menu) above a full-width content area. */
export function AppShell<T extends string>({ navItems, active, onNavigate, children }: AppShellProps<T>) {
  return (
    <div className="shell">
      <header className="app-bar">
        <div className="app-bar__brand">
          <Logo />
        </div>

        <PillNav items={navItems} value={active} onChange={onNavigate} ariaLabel={TEXT.nav.ariaLabel} />

        <div className="app-bar__end">
          <UserMenu />
        </div>
      </header>

      <main className="shell__main">
        <div className="shell__content">{children}</div>
      </main>
    </div>
  );
}
