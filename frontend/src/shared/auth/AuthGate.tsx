import { useEffect, type ReactNode } from 'react';
import { LogOut, RotateCcw, ShieldAlert, ShieldX } from 'lucide-react';
import { TEXT } from '../config/constants';
import { Button, StatusScreen } from '../ui';
import { useAuth } from './useAuth';

/**
 * Shows the app only to signed-in users with access. Signed-out visitors go straight to the
 * branded login page; there is no extra "Sign in" button screen.
 */
export function AuthGate({ children }: { children: ReactNode }) {
  const { state, signIn, signOut } = useAuth();

  useEffect(() => {
    if (state.status === 'signedOut') {
      signIn();
    }
  }, [state.status, signIn]);

  switch (state.status) {
    case 'signedIn':
      return <>{children}</>;
    case 'loading':
      return <StatusScreen loading text={TEXT.auth.loading} />;
    case 'signedOut':
      return <StatusScreen loading text={TEXT.auth.redirecting} />;
    case 'noAccess':
      return (
        <StatusScreen
          icon={ShieldX}
          title={TEXT.auth.noAccessTitle}
          text={TEXT.auth.noAccessBody(state.email)}
          action={
            <Button variant="outline" icon={LogOut} onClick={signOut}>
              {TEXT.auth.signOut}
            </Button>
          }
        />
      );
    case 'error':
      return (
        <StatusScreen
          icon={ShieldAlert}
          text={state.message}
          action={
            <Button icon={RotateCcw} onClick={signIn}>
              {TEXT.auth.retry}
            </Button>
          }
        />
      );
  }
}
