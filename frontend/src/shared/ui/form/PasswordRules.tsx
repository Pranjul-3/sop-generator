import { Check, X } from 'lucide-react';
import { TEXT } from '../../config/constants';
import { PASSWORD_RULES } from './passwordPolicy';

/** Live checklist of password requirements. Pass the current password, or omit it to only list the rules. */
export function PasswordRules({ password }: { password?: string }) {
  return (
    <div className="password-rules">
      <span className="password-rules__heading">{TEXT.passwordRuleLabels.heading}</span>
      <ul>
        {PASSWORD_RULES.map((rule) => {
          const met = password !== undefined && rule.test(password);
          const state = password === undefined || password === '' ? 'idle' : met ? 'met' : 'unmet';
          return (
            <li key={rule.id} className={`password-rules__item password-rules__item--${state}`}>
              {state === 'met' ? (
                <Check size={14} aria-label={TEXT.passwordRuleLabels.met} />
              ) : (
                <X size={14} aria-label={TEXT.passwordRuleLabels.notMet} />
              )}
              <span>{rule.label}</span>
            </li>
          );
        })}
      </ul>
    </div>
  );
}
