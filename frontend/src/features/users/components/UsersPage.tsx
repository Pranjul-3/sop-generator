import { useCallback, useState } from 'react';
import { Trash2, UserPlus } from 'lucide-react';
import { TEXT } from '../../../shared/config/constants';
import { useDisclosure } from '../../../shared/hooks';
import { USERS_CONFIG } from '../../../shared/config/users.config';
import { Button, Page, Pagination, SearchInput, TitleBar, useConfirm } from '../../../shared/ui';
import type { ManagedUser } from '../../../shared/types/users';
import { useUsers } from '../hooks/useUsers';
import { AddUserModal } from './AddUserModal';
import { LoginDetailsModal } from './LoginDetailsModal';
import { UsersTable } from './UsersTable';

export function UsersPage({ currentUserEmail }: { currentUserEmail: string }) {
  const users = useUsers();
  const { isAdding, deletingId, addUser, removeUser } = users;
  const confirm = useConfirm();
  const addDialog = useDisclosure();
  const [loginUser, setLoginUser] = useState<ManagedUser | null>(null);
  const { refresh } = users;
  const handleReset = useCallback(() => void refresh(), [refresh]);
  const U = TEXT.users;

  const handleDelete = useCallback(
    async (user: ManagedUser) => {
      const ok = await confirm({
        title: U.deleteConfirmTitle,
        message: U.deleteConfirmBody(user.email),
        confirmLabel: U.delete,
        tone: 'danger',
        icon: Trash2,
      });
      if (ok) {
        await removeUser(user);
      }
    },
    [confirm, removeUser, U],
  );

  return (
    <Page
      bodyScroll={false}
      header={
        <TitleBar
          title={U.heading}
          subtitle={U.intro}
          actions={
            <>
              <SearchInput value={users.query} onChange={users.setQuery} placeholder={U.search} />
              <Button icon={UserPlus} onClick={addDialog.open}>
                {U.addButton}
              </Button>
            </>
          }
        />
      }
    >
      <UsersTable
        users={users.rows}
        hasAnyUsers={users.hasAnyUsers}
        currentUserEmail={currentUserEmail}
        isLoading={users.isLoading}
        deletingId={deletingId}
        onDelete={(user) => void handleDelete(user)}
        onShowLogin={setLoginUser}
        footer={
          users.total > 0 ? (
            <Pagination
              page={users.page}
              pageSize={users.pageSize}
              total={users.total}
              onPageChange={users.setPage}
              onPageSizeChange={users.setPageSize}
              pageSizeOptions={USERS_CONFIG.pageSizeOptions}
            />
          ) : undefined
        }
      />
      <LoginDetailsModal user={loginUser} onClose={() => setLoginUser(null)} onReset={handleReset} />
      <AddUserModal open={addDialog.isOpen} isAdding={isAdding} approverExists={users.approverExists} onAdd={addUser} onClose={addDialog.close} />
    </Page>
  );
}
