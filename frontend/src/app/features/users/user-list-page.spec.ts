import { page, openUsersPage, user, UsersPageTest } from './users.page-testing';

describe('UserListPage', () => {
  let t: UsersPageTest;

  afterEach(() => t.backend.verify());

  function rows(): string[] {
    return [...t.page().querySelectorAll('tr.mat-mdc-row')].map((row) =>
      [...row.querySelectorAll('td')].map((cell) => cell.textContent?.trim()).join(' | '),
    );
  }

  it('shows the page of users that the address asks for', async () => {
    t = await openUsersPage('/users?page=1&size=10');

    (await t.request('/api/users?page=1&size=10')).flush(
      page([user(), user({ id: 'u-2', role: 'ADMIN', enabled: false })], {
        page: 1,
        size: 10,
        totalItems: 12,
      }),
    );
    await t.settle();

    expect(rows()).toEqual([
      'Luis Gómez | luis@example.com | Cliente | Activo | 10/12/2026',
      'Luis Gómez | luis@example.com | Administrador | Inactivo | 10/12/2026',
    ]);
    expect(t.page().textContent).toContain('11 – 12 de 12');
    expect(t.page().querySelector('a[href="/users/u-2"]')).not.toBeNull();
  });

  it('asks for the first page with the default size when the address is not valid', async () => {
    t = await openUsersPage('/users?page=-4&size=999');

    (await t.request('/api/users?page=0&size=20')).flush(page([]));
    await t.settle();

    expect(t.page().textContent).toContain('No hay usuarios en esta página.');
  });

  it('keeps the page in the address when the user moves to the next one', async () => {
    t = await openUsersPage('/users');
    (await t.request('/api/users?page=0&size=20')).flush(page([user()], { totalItems: 45 }));
    await t.settle();

    t.button('Página siguiente').click();

    (await t.request('/api/users?page=1&size=20')).flush(page([user()], { page: 1 }));
    await t.settle();
    expect(t.router.url).toBe('/users?page=1&size=20');
  });

  it('explains a failed load and tries again', async () => {
    t = await openUsersPage('/users');

    (await t.request('/api/users?page=0&size=20')).flush(null, {
      status: 500,
      statusText: 'Server Error',
    });
    await t.settle();
    expect(t.page().textContent).toContain('Ocurrió un error inesperado.');

    t.button('Reintentar').click();
    (await t.request('/api/users?page=0&size=20')).flush(page([user()]));
    await t.settle();
    expect(rows()).toHaveLength(1);
  });

  it('is not open to customers', async () => {
    t = await openUsersPage('/users', 'CUSTOMER');

    expect(t.router.url).toBe('/');
    t.backend.expectNone('/api/users?page=0&size=20');
  });
});
