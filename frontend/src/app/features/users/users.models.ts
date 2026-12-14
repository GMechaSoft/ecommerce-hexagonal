import { Role } from '../../core/auth/auth.models';

/** Body of `POST /api/users` (`CreateUserRequest` in the backend). */
export interface CreateUserRequest {
  email: string;
  fullName: string;
  password: string;
  role: Role;
}

const ROLE_LABELS: Readonly<Record<Role, string>> = {
  ADMIN: 'Administrador',
  CUSTOMER: 'Cliente',
};

/** How a role is shown to people. */
export function roleLabel(role: Role): string {
  return ROLE_LABELS[role];
}
