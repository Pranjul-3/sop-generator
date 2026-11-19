/** AUTHOR creates SOPs, ADMIN also manages users, APPROVER only reviews and approves (one user). */
export type UserRole = 'AUTHOR' | 'ADMIN' | 'APPROVER';

export interface ManagedUser {
  id: string;
  email: string;
  firstName: string;
  lastName: string;
  role: UserRole;
  /** Approver only, e.g. "Quality Manager". */
  designation: string | null;
  external: boolean;
  mustChangePassword: boolean;
  createdAt: string;
}

export interface NewUserRequest {
  email: string;
  firstName: string;
  lastName: string;
  role: UserRole;
  /** Required for the approver, null otherwise. */
  designation: string | null;
}

export interface CreatedUserResponse {
  user: ManagedUser;
  temporaryPassword: string;
}

export interface UserPage {
  items: ManagedUser[];
  total: number;
  /** Zero-based. */
  page: number;
  size: number;
  /** Only one approver is allowed. */
  approverExists: boolean;
}

/** Sign-in details an admin can share. */
export interface LoginDetails {
  username: string;
  /** Null when the user has set their own password, or the temporary one cannot be shown. */
  temporaryPassword: string | null;
  /** True when the user has already chosen their own password. */
  passwordSet: boolean;
}
