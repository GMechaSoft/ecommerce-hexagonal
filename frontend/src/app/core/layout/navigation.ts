import { Role } from '../auth/auth.models';

/** Who sees a menu entry: everybody, any signed-in user, or only one role. */
export type Audience = 'everyone' | 'signed-in' | Role;

export interface NavItem {
  label: string;
  path: string;
  audience: Audience;
}

/** The main menu. Each feature adds its entry when its routes exist. */
export const NAV_ITEMS: readonly NavItem[] = [
  { label: 'Inicio', path: '/', audience: 'everyone' },
  { label: 'Productos', path: '/products', audience: 'everyone' },
  { label: 'Órdenes', path: '/orders', audience: 'signed-in' },
  { label: 'Inventario', path: '/inventory', audience: 'ADMIN' },
  { label: 'Usuarios', path: '/users', audience: 'ADMIN' },
  { label: 'Reportes', path: '/reports', audience: 'ADMIN' },
  { label: 'Auditoría', path: '/audit', audience: 'ADMIN' },
];

export function isVisibleTo(item: NavItem, role: Role | null): boolean {
  switch (item.audience) {
    case 'everyone':
      return true;
    case 'signed-in':
      return role !== null;
    default:
      return item.audience === role;
  }
}
