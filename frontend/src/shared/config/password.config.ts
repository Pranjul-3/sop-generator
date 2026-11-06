/** Password rules. Must match the Keycloak realm passwordPolicy (docker/keycloak/sop-generator-realm.json). */
export const PASSWORD_CONFIG = {
  minLength: 10,
  maxLength: 64,
  requireUppercase: true,
  requireLowercase: true,
  requireDigit: true,
  requireSpecial: true,
} as const;
