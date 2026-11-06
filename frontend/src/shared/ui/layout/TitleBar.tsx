import type { ReactNode } from 'react';
import { ArrowLeft } from 'lucide-react';
import { IconButton } from '../button/IconButton';
import { InfoTip } from '../feedback/InfoTip';

interface TitleBarProps {
  title: string;
  subtitle?: string;
  /** Help text in an "i" tooltip next to the title (instead of, or as well as, a subtitle). */
  tooltip?: string;
  /** Shows a back arrow before the title. */
  onBack?: () => void;
  backLabel?: string;
  actions?: ReactNode;
}

export function TitleBar({ title, subtitle, tooltip, onBack, backLabel = 'Back', actions }: TitleBarProps) {
  return (
    <div className="title-bar">
      <div className="title-bar__main">
        {onBack && <IconButton icon={ArrowLeft} label={backLabel} onClick={onBack} />}
        <div className="title-bar__text">
          <div className="title-bar__heading">
            <h1 className="title-bar__title" title={title}>
              {title}
            </h1>
            {tooltip && <InfoTip text={tooltip} placement="bottom" />}
          </div>
          {subtitle && <p className="title-bar__subtitle">{subtitle}</p>}
        </div>
      </div>
      {actions && <div className="title-bar__actions">{actions}</div>}
    </div>
  );
}
