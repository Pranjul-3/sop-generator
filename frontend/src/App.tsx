import { useEffect, useMemo, useRef } from 'react';
import { Navigate, Route, Routes, useLocation, useNavigate } from 'react-router-dom';
import { FilePlus2, Files, Users } from 'lucide-react';
import { AppShell, type NavItem } from './app/AppShell';
import { ForbiddenPage } from './app/ForbiddenPage';
import { useAuth } from './shared/auth/useAuth';
import { APP_CONFIG } from './shared/config/app.config';
import { TEXT } from './shared/config/constants';
import { DEFAULT_ROUTE, ROUTES, sopPath } from './shared/config/routes.config';
import { GeneratePage } from './features/sop/components/GeneratePage';
import { SavedSopPage } from './features/sop/components/SavedSopPage';
import { SopListPage } from './features/sop/components/SopListPage';
import { useSopGeneration } from './features/sop/hooks/useSopGeneration';
import { UsersPage } from './features/users/components/UsersPage';

type NavRoute = typeof ROUTES.library | typeof ROUTES.generate | typeof ROUTES.users;

/** Which top-bar tab a path belongs to: an open SOP counts as "My SOPs". */
const tabFor = (pathname: string): NavRoute =>
  pathname === ROUTES.users ? ROUTES.users : pathname === ROUTES.generate ? ROUTES.generate : ROUTES.library;

export function App() {
  const { state } = useAuth();
  const generation = useSopGeneration();
  const navigate = useNavigate();
  const { pathname } = useLocation();

  const currentUser = state.status === 'signedIn' ? state.user : null;
  const isAdmin = currentUser?.roles.includes(APP_CONFIG.adminRole) ?? false;

  // The current path, read by the effect below without re-running it on every navigation.
  const pathnameRef = useRef(pathname);
  useEffect(() => {
    pathnameRef.current = pathname;
  }, [pathname]);

  // A NEW generated SOP (already saved) opens in the editor if the user is still on the form.
  // Elsewhere they only get the "SOP generated" toast and find it under My SOPs.
  const handledResult = useRef(generation.result);
  useEffect(() => {
    const result = generation.result;
    if (result === handledResult.current) {
      return;
    }
    handledResult.current = result;
    if (result && pathnameRef.current === ROUTES.generate) {
      void navigate(sopPath(result.id));
    }
  }, [generation.result, navigate]);

  const navItems = useMemo<NavItem<NavRoute>[]>(
    () => [
      { value: ROUTES.library, label: TEXT.nav.library, icon: Files },
      { value: ROUTES.generate, label: TEXT.nav.sops, icon: FilePlus2 },
      ...(isAdmin ? [{ value: ROUTES.users, label: TEXT.nav.users, icon: Users }] : []),
    ],
    [isAdmin],
  );

  return (
    <AppShell navItems={navItems} active={tabFor(pathname)} onNavigate={(route) => void navigate(route)}>
      <Routes>
        <Route path={ROUTES.home} element={<Navigate to={DEFAULT_ROUTE} replace />} />
        <Route path={ROUTES.library} element={<SopListPage isAdmin={isAdmin} />} />
        <Route
          path={ROUTES.generate}
          element={
            <GeneratePage
              isAdmin={isAdmin}
              isGenerating={generation.isGenerating}
              elapsedSeconds={generation.elapsedSeconds}
              onGenerate={(request) => void generation.generate(request)}
            />
          }
        />
        <Route path={ROUTES.sop} element={<SavedSopPage isAdmin={isAdmin} />} />
        <Route
          path={ROUTES.users}
          element={isAdmin && currentUser ? <UsersPage currentUserEmail={currentUser.email} /> : <ForbiddenPage />}
        />
        <Route path="*" element={<Navigate to={DEFAULT_ROUTE} replace />} />
      </Routes>
    </AppShell>
  );
}
