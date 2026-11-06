import { APP_CONFIG } from '../../config/app.config';
import { TEXT } from '../../config/constants';

export function Logo({ size = 'md' }: { size?: 'md' | 'lg' }) {
  return <img className={`logo logo--${size}`} src={APP_CONFIG.logoUrl} alt={TEXT.app.logoAlt} />;
}
