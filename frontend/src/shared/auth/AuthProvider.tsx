import { useCallback, useEffect, useMemo, useState, type ReactNode } from 'react';
import { ApiError, getJson } from '../api/httpClient';
import { TEXT } from '../config/constants';
import { logger } from '../lib/logger';
import { pendingSaves } from '../lib/pendingSaves';
import { AuthContext, type AuthApi, type AuthState, type CurrentUser } from './authContext';
import { restoreSession, signIn as startSignIn, signOut as startSignOut } from './authClient';

const FORBIDDEN = 403;

/** Restores the login session on load and checks with the API that the user is allowed in. */
export function AuthProvider({ children }: { children: ReactNode }) {
  const [state, setState] = useState<AuthState>({ status: 'loading' });

  useEffect(() => {
    let cancelled = false;
    const load = async () => {
      try {
        const session = await restoreSession();
        if (!session) {
          return { status: 'signedOut' } as const;
        }
        try {
          const user = await getJson<CurrentUser>('/api/v1/me');
          return { status: 'signedIn', user } as const;
        } catch (error) {
          if (error instanceof ApiError && error.status === FORBIDDEN) {
            const email = typeof session.profile.email === 'string' ? session.profile.email : '';
            return { status: 'noAccess', email } as const;
          }
          throw error;
        }
      } catch (error) {
        logger.error('Sign-in failed', error);
        const message = error instanceof ApiError ? error.message : TEXT.auth.loginFailed;
        return { status: 'error', message } as const;
      }
    };
    void load().then((next) => {
      if (!cancelled) {
        setState(next);
      }
    });
    return () => {
      cancelled = true;
    };
  }, []);

  const signIn = useCallback(() => void startSignIn(), []);
  // Finish pending auto-saves first, so the last edits are not lost by the redirect.
  const signOut = useCallback(() => void pendingSaves.flushAll().then(() => startSignOut()), []);

  const api = useMemo<AuthApi>(() => ({ state, signIn, signOut }), [state, signIn, signOut]);

  return <AuthContext.Provider value={api}>{children}</AuthContext.Provider>;
}
