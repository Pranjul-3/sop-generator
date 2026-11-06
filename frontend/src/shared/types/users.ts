export interface ManagedUser {
  id: string;
  email: string;
  firstName: string;
  lastName: string;
  admin: boolean;
  external: boolean;
  mustChangePassword: boolean;
  createdAt: string;
}

export interface NewUserRequest {
  email: string;
  firstName: string;
  lastName: string;
  admin: boolean;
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
}

/** Sign-in details an admin can share. */
export interface LoginDetails {
  username: string;
  /** Null when the user has set their own password, or the temporary one cannot be shown. */
  temporaryPassword: string | null;
  /** True when the user has already chosen their own password. */
  passwordSet: boolean;
}
