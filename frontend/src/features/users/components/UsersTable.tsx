import { useMemo, type ReactNode } from 'react';
import { KeyRound, Trash2, Users } from 'lucide-react';
import { APP_CONFIG } from '../../../shared/config/app.config';
import { TEXT } from '../../../shared/config/constants';
import { fullName } from '../../../shared/lib/user';
import { Avatar, Button, Chip, ChipGroup, DataTable, IconButton, type DataTableColumn } from '../../../shared/ui';
import type { ManagedUser } from '../../../shared/types/users';

interface Props {
  users: readonly ManagedUser[];
  /** False when there are no users at all (vs. no search matches). */
  hasAnyUsers: boolean;
  currentUserEmail: string;
  isLoading: boolean;
  deletingId: string | null;
  onDelete: (user: ManagedUser) => void;
  onShowLogin: (user: ManagedUser) => void;
  footer?: ReactNode;
}

export function UsersTable({ users, hasAnyUsers, currentUserEmail, isLoading, deletingId, onDelete, onShowLogin, footer }: Props) {
  const C = TEXT.users.columns;
  const U = TEXT.users;
  const columns = useMemo<DataTableColumn<ManagedUser>[]>(() => {
    const isMe = (user: ManagedUser) => user.email.toLowerCase() === currentUserEmail.toLowerCase();
    return [
      {
        key: 'name',
        header: C.name,
        render: (user) => (
          <div className="user-cell">
            <Avatar name={fullName(user)} size={30} />
            <span className="user-cell__name">
              {fullName(user)}
              {isMe(user) && <span className="user-cell__you">{U.you}</span>}
            </span>
          </div>
        ),
      },
      { key: 'email', header: C.email, hideOnMobile: true, render: (user) => user.email },
      {
        key: 'role',
        header: C.role,
        render: (user) => (
          <ChipGroup>
            <RoleChip user={user} />
            {user.external && (
              <Chip tone="warning" tooltip={U.externalTooltip(APP_CONFIG.internalEmailDomain)}>
                {U.badgeExternal}
              </Chip>
            )}
          </ChipGroup>
        ),
      },
      {
        key: 'status',
        header: C.status,
        hideOnMobile: true,
        render: (user) =>
          user.mustChangePassword ? (
            <Chip tone="neutral" tooltip={U.pendingTooltip}>
              {U.badgePending}
            </Chip>
          ) : (
            <Chip tone="success">{U.statusActive}</Chip>
          ),
      },
      {
        key: 'login',
        header: C.login,
        render: (user) =>
          isMe(user) ? null : (
            <Button variant="outline" size="sm" icon={KeyRound} aria-label={U.loginDetailsFor(user.email)} onClick={() => onShowLogin(user)}>
              {U.loginDetails}
            </Button>
          ),
      },
      {
        key: 'actions',
        header: C.actions,
        align: 'end',
        visuallyHiddenHeader: true,
        render: (user) =>
          isMe(user) ? null : (
            <IconButton
              icon={Trash2}
              label={`${U.delete} ${user.email}`}
              variant="danger"
              showTooltip
              loading={deletingId === user.id}
              onClick={() => onDelete(user)}
            />
          ),
      },
    ];
  }, [C, U, currentUserEmail, deletingId, onDelete, onShowLogin]);

  return (
    <DataTable
      columns={columns}
      rows={users}
      rowKey={(user) => user.id}
      loading={isLoading}
      emptyIcon={Users}
      emptyText={hasAnyUsers ? U.noMatches : U.empty}
      footer={footer}
    />
  );
}

function RoleChip({ user }: { user: ManagedUser }) {
  const U = TEXT.users;
  switch (user.role) {
    case 'ADMIN':
      return (
        <Chip tone="brand" tooltip={U.adminTooltip}>
          {U.roleAdmin}
        </Chip>
      );
    case 'APPROVER':
      return (
        <Chip tone="success" tooltip={user.designation ? U.approverTooltip(user.designation) : undefined}>
          {U.roleApprover}
        </Chip>
      );
    case 'AUTHOR':
      return <Chip tone="info">{U.roleAuthor}</Chip>;
  }
}
