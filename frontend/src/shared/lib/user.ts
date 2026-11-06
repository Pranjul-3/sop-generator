interface NamedUser {
  firstName: string;
  lastName: string;
  email: string;
}

/** "First Last", falling back to the email. */
export const fullName = (user: NamedUser): string => `${user.firstName} ${user.lastName}`.trim() || user.email;
