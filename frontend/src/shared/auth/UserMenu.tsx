import { LogOut } from 'lucide-react';
import { APP_CONFIG } from '../config/app.config';
import { FLOATING_CONFIG } from '../config/floating.config';
import { TEXT } from '../config/constants';
import { isExternalEmail } from '../lib/validators';
import { Avatar, Chip, ChipGroup, DropdownMenu, PillButton, ProfileCard } from '../ui';
import { useAuth } from './useAuth';

export function UserMenu() {
  const { state, signOut } = useAuth();
  if (state.status !== 'signedIn') {
    return null;
  }
  const { user } = state;
  const displayName = user.name || user.email;
  const isAdmin = user.roles.includes(APP_CONFIG.adminRole);
  const external = isExternalEmail(user.email, APP_CONFIG.internalEmailDomain);
  const U = TEXT.users;

  return (
    <DropdownMenu
      align="end"
      gap={FLOATING_CONFIG.appBarMenuGap}
      trigger={({ isOpen, buttonProps }) => (
        <PillButton
          leading={<Avatar name={displayName} size={30} />}
          label={displayName}
          collapseLabelOnMobile
          open={isOpen}
          aria-label={TEXT.auth.menu}
          {...buttonProps}
        />
      )}
      header={
        <ProfileCard name={displayName} email={user.email} identity="mobile" caption={TEXT.auth.signedInAs}>
          <ChipGroup>
            {isAdmin ? (
              <Chip tone="brand" tooltip={U.adminTooltip}>
                {U.roleAdmin}
              </Chip>
            ) : (
              <Chip tone="info">{U.roleAuthor}</Chip>
            )}
            {external && (
              <Chip tone="warning" tooltip={U.externalTooltip(APP_CONFIG.internalEmailDomain)}>
                {U.badgeExternal}
              </Chip>
            )}
          </ChipGroup>
        </ProfileCard>
      }
      items={[{ label: TEXT.auth.signOut, icon: LogOut, onSelect: signOut }]}
    />
  );
}
