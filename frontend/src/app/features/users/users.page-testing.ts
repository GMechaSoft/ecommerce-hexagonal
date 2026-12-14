import { Page } from '../../core/api/page';
import { Role, User } from '../../core/auth/auth.models';
import { openRoutedPage, RoutedPageTest } from '../../shared/testing/routed-page.testing';
// Loads the lazy chunk once, when the spec file is imported: the routes still load it with
// `loadChildren`, but no longer within the time limit of the first test of each file.
import './users.routes';

/** Test data: a user other than the signed-in one. */
export function user(overrides: Partial<User> = {}): User {
  return {
    id: '0b6f3c2a-1d4e-4f8a-9b7c-5e2d1a3f4b6c',
    email: 'luis@example.com',
    fullName: 'Luis Gómez',
    role: 'CUSTOMER',
    enabled: true,
    createdAt: '2026-12-10T09:30:00Z',
    ...overrides,
  };
}

export function page(items: User[], overrides: Partial<Page<User>> = {}): Page<User> {
  return { items, page: 0, size: 20, totalItems: items.length, ...overrides };
}

export type UsersPageTest = RoutedPageTest;

/** Opens a user page signed in as `role`, an administrator unless the test says otherwise. */
export function openUsersPage(url: string, role: Role = 'ADMIN'): Promise<UsersPageTest> {
  return openRoutedPage(url, role);
}
