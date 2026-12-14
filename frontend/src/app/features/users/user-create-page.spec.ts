import { openUsersPage, user, UsersPageTest } from './users.page-testing';

describe('UserCreatePage', () => {
  let t: UsersPageTest;

  afterEach(() => t.backend.verify());

  async function chooseRole(label: string): Promise<void> {
    t.page().querySelector<HTMLElement>('mat-select')?.click();
    await t.settle();
    [...document.querySelectorAll<HTMLElement>('mat-option')]
      .find((option) => option.textContent?.includes(label))
      ?.click();
    await t.settle();
  }

  async function fill(): Promise<void> {
    t.type('fullName', ' Luis Gómez ');
    t.type('email', ' luis@example.com ');
    t.type('password', 'secret-123');
    t.type('confirmPassword', 'secret-123');
    await t.settle();
  }

  async function submit(): Promise<void> {
    t.button('Crear usuario').click();
  }

  it('does not send the form until a role is chosen', async () => {
    t = await openUsersPage('/users/new');
    await fill();

    await submit();
    await t.settle();

    t.backend.expectNone('/api/users');
    expect(t.page().textContent).toContain('Este campo es obligatorio.');
    expect(t.button('Cancelar').getAttribute('href')).toBe('/users');
  });

  it('creates the user and opens it', async () => {
    t = await openUsersPage('/users/new');
    await fill();
    await chooseRole('Administrador');

    await submit();
    const request = await t.request('/api/users');
    expect(request.request.body).toEqual({
      email: 'luis@example.com',
      fullName: 'Luis Gómez',
      password: 'secret-123',
      role: 'ADMIN',
    });
    request.flush(user({ role: 'ADMIN' }), { status: 201, statusText: 'Created' });

    (await t.request(`/api/users/${user().id}`)).flush(user({ role: 'ADMIN' }));
    await t.settle();
    expect(t.router.url).toBe(`/users/${user().id}`);
  });

  it('shows an email already in use next to the field', async () => {
    t = await openUsersPage('/users/new');
    await fill();
    await chooseRole('Cliente');

    await submit();
    (await t.request('/api/users')).flush(
      { status: 409, detail: 'A user with this email already exists' },
      { status: 409, statusText: 'Conflict' },
    );
    await t.settle();

    expect(t.page().textContent).toContain('Ya existe un usuario con este email.');
    expect(t.router.url).toBe('/users/new');
  });
});
