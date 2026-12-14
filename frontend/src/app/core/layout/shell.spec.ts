import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { AuthSession } from '../auth/auth-session';
import { loginResult } from '../auth/auth.testing';
import { isVisibleTo, NavItem } from './navigation';
import { Shell } from './shell';

describe('Shell', () => {
  beforeEach(() => {
    sessionStorage.clear();
    TestBed.configureTestingModule({ imports: [Shell], providers: [provideRouter([])] });
  });

  async function render(): Promise<HTMLElement> {
    const fixture = TestBed.createComponent(Shell);
    await fixture.whenStable();
    return fixture.nativeElement as HTMLElement;
  }

  it('offers the login to an anonymous user', async () => {
    const page = await render();

    expect(page.textContent).toContain('Iniciar sesión');
    expect(page.querySelector('[data-testid="current-user"]')).toBeNull();
  });

  it('shows the signed-in user and signs them out', async () => {
    const session = TestBed.inject(AuthSession);
    session.start(loginResult('ADMIN'));
    vi.spyOn(TestBed.inject(Router), 'navigateByUrl').mockResolvedValue(true);
    const page = await render();

    expect(page.querySelector('[data-testid="current-user"]')?.textContent).toContain('Ana Pérez');

    const signOut = [...page.querySelectorAll('button')].find((b) =>
      b.textContent?.includes('Cerrar sesión'),
    );
    signOut?.click();

    expect(session.isAuthenticated()).toBe(false);
  });
});

describe('isVisibleTo', () => {
  const item = (audience: NavItem['audience']): NavItem => ({ label: 'x', path: '/x', audience });

  it('shows public entries to everybody', () => {
    expect(isVisibleTo(item('everyone'), null)).toBe(true);
  });

  it('shows signed-in entries to any role, but not to anonymous users', () => {
    expect(isVisibleTo(item('signed-in'), 'CUSTOMER')).toBe(true);
    expect(isVisibleTo(item('signed-in'), null)).toBe(false);
  });

  it('shows role entries only to that role', () => {
    expect(isVisibleTo(item('ADMIN'), 'ADMIN')).toBe(true);
    expect(isVisibleTo(item('ADMIN'), 'CUSTOMER')).toBe(false);
    expect(isVisibleTo(item('ADMIN'), null)).toBe(false);
  });
});
