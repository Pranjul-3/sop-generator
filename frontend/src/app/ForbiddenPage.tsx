import { useNavigate } from 'react-router-dom';
import { ShieldX } from 'lucide-react';
import { TEXT } from '../shared/config/constants';
import { DEFAULT_ROUTE } from '../shared/config/routes.config';
import { Button, EmptyState } from '../shared/ui';

/** Shown when a signed-in user opens a page their role does not allow (e.g. a direct link). */
export function ForbiddenPage() {
  const navigate = useNavigate();
  return (
    <div className="forbidden">
      <EmptyState
        icon={ShieldX}
        title={TEXT.forbidden.title}
        text={TEXT.forbidden.text}
        action={<Button onClick={() => void navigate(DEFAULT_ROUTE)}>{TEXT.forbidden.back}</Button>}
      />
    </div>
  );
}
