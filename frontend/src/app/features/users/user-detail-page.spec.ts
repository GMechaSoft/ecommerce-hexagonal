import { loginResult } from '../../core/auth/auth.testing';
import { openUsersPage, user, UsersPageTest } from './users.page-testing';

describe('UserDetailPage', () => {
  let t: UsersPageTest;
  const url = `/api/users/${user().id}`;

  afterEach(() => t.backend.verify());

  async function open(shown = user()): Promise<void> {
    t = await openUsersPage(`/users/${shown.id}`);
    (await t.request(`/api/users/${shown.id}`)).flush(shown);
    await t.settle();
  }

  function status(): string | undefined {
    return t.page().querySelector('[data-testid="status"]')?.textContent?.trim();
  }

  it('shows the user', async () => {
    await open();

    expect(t.page().textContent).toContain('Luis Gómez');
    expect(t.page().textContent).toContain('luis@example.com');
    expect(t.page().textContent).toContain('Cliente');
    expect(status()).toBe('Activo');
    expect(t.button('Volver a la lista').getAttribute('href')).toBe('/users');
  });

  it('enables a disabled user without asking', async () => {
    await open(user({ enabled: false }));

    t.button('Activar').click();
    const request = await t.request(url);
    expect(request.request.method).toBe('PATCH');
    expect(request.request.body).toEqual({ enabled: true });
    request.flush(user({ enabled: true }));
    await t.settle();

    expect(status()).toBe('Activo');
  });

  it('asks before disabling and does nothing if the user cancels', async () => {
    await open();

    t.button('Desactivar').click();
    await t.settle();
    expect(document.querySelector('mat-dialog-container')?.textContent).toContain(
      'Luis Gómez no podrá iniciar sesión',
    );
    t.button('Cancelar').click();
    await t.settle();

    t.backend.expectNone(url);
    expect(status()).toBe('Activo');
  });

  it('disables the user once confirmed', async () => {
    await open();

    t.button('Desactivar').click();
    await t.settle();
    [...document.querySelectorAll<HTMLElement>('mat-dialog-container button')]
      .find((button) => button.textContent?.includes('Desactivar'))
      ?.click();
    const request = await t.request(url);
    expect(request.request.body).toEqual({ enabled: false });
    request.flush(user({ enabled: false }));
    await t.settle();

    expect(status()).toBe('Inactivo');
  });

  it('does not let administrators disable their own account', async () => {
    await open(loginResult('ADMIN').user);

    expect(t.button('Desactivar').hasAttribute('disabled')).toBe(true);
    expect(t.page().textContent).toContain('no puedes desactivarla');
  });

  it('shows the reason when the API refuses the change', async () => {
    await open(user({ enabled: false }));

    t.button('Activar').click();
    (await t.request(url)).flush(
      { status: 422, detail: 'An administrator cannot disable their own account' },
      { status: 422, statusText: 'Unprocessable Content' },
    );
    await t.settle();

    expect(t.page().querySelector('[role="alert"]')?.textContent).toContain(
      'An administrator cannot disable their own account',
    );
    expect(status()).toBe('Inactivo');
  });

  it.each([400, 404])('explains that the user does not exist (%i)', async (code) => {
    t = await openUsersPage('/users/missing');

    (await t.request('/api/users/missing')).flush(
      { status: code },
      { status: code, statusText: 'Error' },
    );
    await t.settle();

    expect(t.page().textContent).toContain('No se encontró el usuario.');
  });
});
