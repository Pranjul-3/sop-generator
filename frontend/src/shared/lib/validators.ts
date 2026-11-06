const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

export const isBlank = (value: string | null | undefined): boolean => !value || value.trim().length === 0;

export const isEmail = (value: string): boolean => EMAIL_PATTERN.test(value.trim());

/** True when the email is valid and not in the given domain (e.g. "malomatia.com"). */
export const isExternalEmail = (email: string, internalDomain: string): boolean =>
  isEmail(email) && !email.trim().toLowerCase().endsWith(`@${internalDomain.toLowerCase()}`);

/** Labels of the required fields that are still empty, in order. */
export const missingFields = (fields: ReadonlyArray<{ label: string; value: string }>): string[] =>
  fields.filter((field) => isBlank(field.value)).map((field) => field.label);
