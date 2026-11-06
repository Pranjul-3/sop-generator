import { TEXT } from '../config/constants';

/** Which characters a text field accepts. */
export type InputRule = 'digits' | 'version' | 'personName' | 'text';

interface RuleDefinition {
  /** Matches every character that is NOT allowed. */
  disallowed: RegExp;
  /** Toast shown when a character is blocked (receives the field label). */
  message: (field: string) => string;
  inputMode?: 'numeric' | 'decimal' | 'text';
}

/**
 * Character rules for inputs. Keep in sync with the backend patterns in
 * backend/src/main/java/com/sopgenerator/common/InputPatterns.java.
 */
export const INPUT_RULES: Record<InputRule, RuleDefinition> = {
  digits: { disallowed: /[^0-9]/g, message: TEXT.inputRules.digits, inputMode: 'numeric' },
  version: { disallowed: /[^0-9.]/g, message: TEXT.inputRules.version, inputMode: 'decimal' },
  personName: { disallowed: /[^\p{L}\s'.-]/gu, message: TEXT.inputRules.personName },
  text: { disallowed: /[<>@#$%^*_=+{}[\]|\\~`"]/g, message: TEXT.inputRules.text },
};

export type InputRejection = 'rule' | 'maxLength' | null;

/**
 * Cleans a typed or pasted value: removes characters the rule does not allow and cuts it to
 * maxLength. `rejected` says what was blocked (the rule wins if both apply).
 */
export function sanitizeInput(value: string, rule?: InputRule, maxLength?: number): { value: string; rejected: InputRejection } {
  let cleaned = rule ? value.replace(INPUT_RULES[rule].disallowed, '') : value;
  let rejected: InputRejection = cleaned !== value ? 'rule' : null;
  if (maxLength !== undefined && cleaned.length > maxLength) {
    cleaned = cleaned.slice(0, maxLength);
    rejected = rejected ?? 'maxLength';
  }
  return { value: cleaned, rejected };
}
