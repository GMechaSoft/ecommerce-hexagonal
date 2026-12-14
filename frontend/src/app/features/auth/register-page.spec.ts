import { TestBed } from '@angular/core/testing';
import { AuthSession } from '../../core/auth/auth-session';
import { loginResult } from '../../core/auth/auth.testing';
import { AuthPageTest, openAuthPage } from './auth.page-testing';

describe('RegisterPage', () => {
  let t: AuthPageTest;

  afterEach(() => t.backend.verify());

  async function fillAndSubmit(confirmation = 'secret-123'): Promise<void> {
    t.type('fullName', ' Ana Pérez ');
    t.type('email', 'ana@example.com');
    t.type('password', 'secret-123');
    t.type('confirmPassword', confirmation);
    await t.submit();
  }

  it('does not send the form when the passwords differ', async () => {
    t = await openAuthPage('/register');

    await fillAndSubmit('secret-124');

    t.backend.expectNone('/api/auth/register');
    expect(t.page().textContent).toContain('Las contraseñas no coinciden.');
  });

  it('creates the account, signs in and goes back to the page the user wanted', async () => {
    t = await openAuthPage('/register?returnUrl=%2Forders%2F42');

    await fillAndSubmit();
    const register = t.backend.expectOne('/api/auth/register');
    expect(register.request.body).toEqual({
      email: 'ana@example.com',
      fullName: 'Ana Pérez',
      password: 'secret-123',
    });
    register.flush(loginResult().user, { status: 201, statusText: 'Created' });
    const login = t.backend.expectOne('/api/auth/login');
    expect(login.request.body).toEqual({ email: 'ana@example.com', password: 'secret-123' });
    login.flush(loginResult());
    await t.settle();

    expect(TestBed.inject(AuthSession).isAuthenticated()).toBe(true);
    expect(t.router.url).toBe('/orders/42');
  });

  it('shows an email already in use next to the field', async () => {
    t = await openAuthPage('/register');

    await fillAndSubmit();
    t.backend.expectOne('/api/auth/register').flush(
      { status: 409, detail: 'A user with this email already exists' },
      {
        status: 409,
        statusText: 'Conflict',
      },
    );
    await t.settle();

    expect(t.page().textContent).toContain('Ya existe una cuenta con este email.');
    t.backend.expectNone('/api/auth/login');
  });

  it('sends the user to the login page when only the automatic sign-in fails', async () => {
    t = await openAuthPage('/register?returnUrl=%2Forders%2F42');

    await fillAndSubmit();
    t.backend
      .expectOne('/api/auth/register')
      .flush(loginResult().user, { status: 201, statusText: 'Created' });
    t.backend
      .expectOne('/api/auth/login')
      .flush(null, { status: 503, statusText: 'Service Unavailable' });
    await t.settle();

    expect(t.router.url).toBe('/login?registered=true&returnUrl=%2Forders%2F42');
    expect(TestBed.inject(AuthSession).isAuthenticated()).toBe(false);
  });
});
