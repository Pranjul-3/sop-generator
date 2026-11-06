import { createContext } from 'react';

export interface CurrentUser {
  email: string;
  name: string;
  roles: string[];
}

export type AuthState =
  | { status: 'loading' }
  | { status: 'signedOut' }
  | { status: 'noAccess'; email: string }
  | { status: 'signedIn'; user: CurrentUser }
  | { status: 'error'; message: string };

export interface AuthApi {
  state: AuthState;
  signIn: () => void;
  signOut: () => void;
}

export const AuthContext = createContext<AuthApi | null>(null);
