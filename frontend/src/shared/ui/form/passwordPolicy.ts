import { PASSWORD_CONFIG } from '../../config/password.config';
import { TEXT } from '../../config/constants';

export interface PasswordRule {
  id: string;
  label: string;
  test: (password: string) => boolean;
}

const L = TEXT.passwordRuleLabels;

/** Rules from PASSWORD_CONFIG, in display order. */
export const PASSWORD_RULES: readonly PasswordRule[] = [
  {
    id: 'length',
    label: L.length(PASSWORD_CONFIG.minLength, PASSWORD_CONFIG.maxLength),
    test: (p) => p.length >= PASSWORD_CONFIG.minLength && p.length <= PASSWORD_CONFIG.maxLength,
  },
  ...(PASSWORD_CONFIG.requireUppercase ? [{ id: 'uppercase', label: L.uppercase, test: (p: string) => /[A-Z]/.test(p) }] : []),
  ...(PASSWORD_CONFIG.requireLowercase ? [{ id: 'lowercase', label: L.lowercase, test: (p: string) => /[a-z]/.test(p) }] : []),
  ...(PASSWORD_CONFIG.requireDigit ? [{ id: 'digit', label: L.digit, test: (p: string) => /\d/.test(p) }] : []),
  ...(PASSWORD_CONFIG.requireSpecial ? [{ id: 'special', label: L.special, test: (p: string) => /[^A-Za-z0-9]/.test(p) }] : []),
];

export const isPasswordValid = (password: string): boolean => PASSWORD_RULES.every((rule) => rule.test(password));
