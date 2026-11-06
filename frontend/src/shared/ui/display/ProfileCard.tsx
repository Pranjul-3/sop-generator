import type { ReactNode } from 'react';
import { Mail } from 'lucide-react';
import { Avatar } from './Avatar';

interface ProfileCardProps {
  name: string;
  email: string;
  /** Show the avatar and name. Set "mobile" when they are already visible elsewhere on wide screens (e.g. the app bar). */
  identity?: 'always' | 'mobile';
  /** Small heading above the details, e.g. "Signed in as". */
  caption?: string;
  /** Chips or other details (e.g. role, external). */
  children?: ReactNode;
}

/** Account summary: (avatar and name), email, and details. */
export function ProfileCard({ name, email, identity = 'always', caption, children }: ProfileCardProps) {
  return (
    <div className={`profile-card profile-card--identity-${identity}`}>
      {caption && <span className="profile-card__caption">{caption}</span>}
      <div className="profile-card__identity">
        <Avatar name={name} size={36} />
        <span className="profile-card__name" title={name}>
          {name}
        </span>
      </div>
      <span className="profile-card__email" title={email}>
        <Mail size={14} aria-hidden="true" />
        <span>{email}</span>
      </span>
      {children && <div className="profile-card__details">{children}</div>}
    </div>
  );
}
