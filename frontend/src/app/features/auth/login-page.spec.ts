import { TestBed } from '@angular/core/testing';
import { AuthSession } from '../../core/auth/auth-session';
import { loginResult } from '../../core/auth/auth.testing';
import { AuthPageTest, openAuthPage } from './auth.page-testing';

describe('LoginPage', () => {
  let t: AuthPageTest;

  afterEach(() => t.backend.verify());

  async function fillAndSubmit(): Promise<void> {
    t.type('email', ' ana@example.com ');
    t.type('password', 'secret-123');
    await t.submit();
  }

  it('does not send an incomplete form and explains why', async () => {
    t = await openAuthPage('/login');

    await t.submit();

    t.backend.expectNone('/api/auth/login');
    expect(t.page().textContent).toContain('Este campo es obligatorio.');
  });

  it('signs in and goes back to the page the user wanted', async () => {
    t = await openAuthPage('/login?returnUrl=%2Forders%2F42');

    await fillAndSubmit();
    const request = t.backend.expectOne('/api/auth/login');
    expect(request.request.body).toEqual({ email: 'ana@example.com', password: 'secret-123' });
    request.flush(loginResult());
    await t.settle();

    expect(TestBed.inject(AuthSession).isAuthenticated()).toBe(true);
    expect(t.router.url).toBe('/orders/42');
  });

  it('ignores a return address outside the app', async () => {
    t = await openAuthPage('/login?returnUrl=%2F%2Fevil.example.com');

    await fillAndSubmit();
    t.backend.expectOne('/api/auth/login').flush(loginResult());
    await t.settle();

    expect(t.router.url).toBe('/');
  });

  it('shows wrong credentials and lets the user try again', async () => {
    t = await openAuthPage('/login');

    await fillAndSubmit();
    t.backend
      .expectOne('/api/auth/login')
      .flush(
        { status: 401, detail: 'Invalid email or password' },
        { status: 401, statusText: 'Unauthorized' },
      );
    await t.settle();

    expect(t.page().querySelector('[role="alert"]')?.textContent).toContain(
      'El email o la contraseña no son correctos.',
    );
    expect(TestBed.inject(AuthSession).isAuthenticated()).toBe(false);
    expect(t.page().querySelector<HTMLButtonElement>('button[type="submit"]')?.disabled).toBe(
      false,
    );
  });

  it('greets a user who has just created their account', async () => {
    t = await openAuthPage('/login?registered=true');

    expect(t.page().querySelector('[role="status"]')?.textContent).toContain(
      'Tu cuenta está creada.',
    );
  });

  it('is not available to a signed-in user', async () => {
    t = await openAuthPage('/');
    TestBed.inject(AuthSession).start(loginResult());

    await t.harness.navigateByUrl('/login');

    expect(t.router.url).toBe('/');
  });
});
