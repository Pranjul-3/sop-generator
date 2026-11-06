import { useState, type FormEvent } from 'react';
import { Mail, PenLine, ShieldCheck, UserPlus } from 'lucide-react';
import { APP_CONFIG } from '../../../shared/config/app.config';
import { TEXT } from '../../../shared/config/constants';
import { isBlank, isEmail, isExternalEmail, missingFields } from '../../../shared/lib/validators';
import { Button, CopyButton, KeyValueList, Modal, PasswordRules, Select, TextInput, type SelectOption } from '../../../shared/ui';
import type { CreatedUserResponse, NewUserRequest } from '../../../shared/types/users';
import { useToast } from '../../../shared/ui/toast/useToast';

type Role = 'author' | 'admin';
const FORM_ID = 'add-user-form';

interface FormState {
  email: string;
  firstName: string;
  lastName: string;
  role: Role;
}

const EMPTY: FormState = { email: '', firstName: '', lastName: '', role: 'author' };

interface Props {
  open: boolean;
  isAdding: boolean;
  onAdd: (request: NewUserRequest) => Promise<CreatedUserResponse | null>;
  onClose: () => void;
}

/** Step 1: enter email, name and role. Step 2: show the one-time sign-in details. */
export function AddUserModal({ open, isAdding, onAdd, onClose }: Props) {
  const toast = useToast();
  const [form, setForm] = useState<FormState>(EMPTY);
  const [submitted, setSubmitted] = useState(false);
  const [created, setCreated] = useState<CreatedUserResponse | null>(null);
  const U = TEXT.users;

  const roleOptions: readonly SelectOption<Role>[] = [
    { value: 'author', label: U.roleAuthor, description: U.roleAuthorDescription, icon: PenLine },
    { value: 'admin', label: U.roleAdmin, description: U.roleAdminDescription, icon: ShieldCheck },
  ];

  const set = (key: 'email' | 'firstName' | 'lastName') => (value: string) => setForm((f) => ({ ...f, [key]: value }));
  const requiredError = (value: string) => (submitted && isBlank(value) ? TEXT.ui.required : undefined);
  const emailError = submitted ? (isBlank(form.email) ? TEXT.ui.required : !isEmail(form.email) ? U.invalidEmail : undefined) : undefined;
  const external = isExternalEmail(form.email, APP_CONFIG.internalEmailDomain);

  const close = () => {
    setForm(EMPTY);
    setSubmitted(false);
    setCreated(null);
    onClose();
  };

  const handleSubmit = async (event: FormEvent) => {
    event.preventDefault();
    setSubmitted(true);
    const missing = missingFields([
      { label: U.email, value: form.email },
      { label: U.firstName, value: form.firstName },
      { label: U.lastName, value: form.lastName },
    ]);
    if (missing.length > 0) {
      toast.error(TEXT.errors.missingFields(missing));
      return;
    }
    if (!isEmail(form.email)) {
      toast.error(U.invalidEmail);
      return;
    }
    const result = await onAdd({
      email: form.email.trim(),
      firstName: form.firstName.trim(),
      lastName: form.lastName.trim(),
      admin: form.role === 'admin',
    });
    if (result) {
      setCreated(result);
    }
  };

  if (created) {
    return (
      <Modal
        open={open}
        title={U.createdModalTitle}
        onClose={close}
        size="sm"
        footer={
          <>
            <CopyButton text={U.copyTemplate(window.location.origin, created.user.email, created.temporaryPassword)} label={U.copy} successMessage={U.copied} />
            <Button onClick={close}>{U.done}</Button>
          </>
        }
      >
        <p className="muted">{U.createdBody}</p>
        <KeyValueList
          items={[
            { label: U.username, value: created.user.email },
            { label: U.temporaryPassword, value: created.temporaryPassword, emphasis: true },
          ]}
        />
        <PasswordRules />
      </Modal>
    );
  }

  return (
    <Modal
      open={open}
      title={U.addModalTitle}
      onClose={close}
      size="sm"
      footer={
        <>
          <Button variant="outline" onClick={close}>
            {U.cancel}
          </Button>
          <Button type="submit" form={FORM_ID} icon={UserPlus} loading={isAdding} loadingText={U.adding}>
            {U.add}
          </Button>
        </>
      }
    >
      <form id={FORM_ID} className="stack" onSubmit={(e) => void handleSubmit(e)} noValidate>
        <TextInput
          label={U.email}
          type="email"
          leadingIcon={Mail}
          value={form.email}
          onChange={set('email')}
          error={emailError}
          hint={external ? U.externalHint(APP_CONFIG.internalEmailDomain) : undefined}
          tooltip={U.emailIsUsername}
          autoComplete="off"
          required
        />
        <div className="grid">
          <TextInput label={U.firstName} allow="personName" maxLength={100} value={form.firstName} onChange={set('firstName')} error={requiredError(form.firstName)} required />
          <TextInput label={U.lastName} allow="personName" maxLength={100} value={form.lastName} onChange={set('lastName')} error={requiredError(form.lastName)} required />
        </div>
        <Select<Role>
          label={U.role}
          value={form.role}
          options={roleOptions}
          onChange={(role) => setForm((f) => ({ ...f, role }))}
          required
        />
      </form>
    </Modal>
  );
}
