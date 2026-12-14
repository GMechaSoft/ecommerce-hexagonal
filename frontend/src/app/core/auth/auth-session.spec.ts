import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { AuthSession } from './auth-session';
import { loginResult } from './auth.testing';

const STORAGE_KEY = 'ecommerce.session';
const ONE_HOUR = 60 * 60 * 1000;

describe('AuthSession', () => {
  let navigate: ReturnType<typeof vi.spyOn>;

  beforeEach(() => {
    vi.useFakeTimers();
    vi.setSystemTime(new Date('2026-12-14T10:00:00Z'));
    sessionStorage.clear();
    TestBed.configureTestingModule({ providers: [provideRouter([])] });
    navigate = vi.spyOn(TestBed.inject(Router), 'navigate').mockResolvedValue(true);
  });

  afterEach(() => {
    vi.useRealTimers();
  });

  it('starts anonymous when nothing is stored', () => {
    const session = TestBed.inject(AuthSession);

    expect(session.isAuthenticated()).toBe(false);
    expect(session.currentUser()).toBeNull();
    expect(session.role()).toBeNull();
    expect(session.accessToken()).toBeNull();
  });

  it('exposes the user and token after a login and stores them', () => {
    const session = TestBed.inject(AuthSession);

    expect(session.start(loginResult('ADMIN'))).toBe(true);

    expect(session.isAuthenticated()).toBe(true);
    expect(session.role()).toBe('ADMIN');
    expect(session.currentUser()?.fullName).toBe('Ana Pérez');
    expect(session.accessToken()).toBe('token-123');
    expect(sessionStorage.getItem(STORAGE_KEY)).toContain('token-123');
  });

  it('restores a stored session after a page reload', () => {
    TestBed.inject(AuthSession).start(loginResult());
    TestBed.resetTestingModule();
    TestBed.configureTestingModule({ providers: [provideRouter([])] });

    const reloaded = TestBed.inject(AuthSession);

    expect(reloaded.isAuthenticated()).toBe(true);
  });

  it('discards a stored session that has already expired', () => {
    sessionStorage.setItem(
      STORAGE_KEY,
      JSON.stringify({ ...loginResult(), expiresAt: '2026-12-14T09:59:59Z' }),
    );

    const session = TestBed.inject(AuthSession);

    expect(session.isAuthenticated()).toBe(false);
    expect(sessionStorage.getItem(STORAGE_KEY)).toBeNull();
  });

  it.each([
    ['not JSON', '{oops'],
    ['without a token', JSON.stringify({ ...loginResult(), accessToken: '' })],
    ['with an unknown role', JSON.stringify({ ...loginResult(), user: { id: 'x', role: 'ROOT' } })],
    ['without a user', JSON.stringify({ accessToken: 't', expiresAt: '2027-01-01T00:00:00Z' })],
  ])('discards stored data %s', (_case, raw) => {
    sessionStorage.setItem(STORAGE_KEY, raw);

    const session = TestBed.inject(AuthSession);

    expect(session.isAuthenticated()).toBe(false);
    expect(sessionStorage.getItem(STORAGE_KEY)).toBeNull();
  });

  it('ignores a login whose token has already expired', () => {
    const session = TestBed.inject(AuthSession);

    expect(session.start(loginResult('CUSTOMER', -1))).toBe(false);

    expect(session.isAuthenticated()).toBe(false);
    expect(sessionStorage.getItem(STORAGE_KEY)).toBeNull();
  });

  it('ends the session when the token expires and goes to the login page', () => {
    const session = TestBed.inject(AuthSession);
    session.start(loginResult('CUSTOMER', ONE_HOUR));

    vi.advanceTimersByTime(ONE_HOUR - 1);
    expect(session.isAuthenticated()).toBe(true);

    vi.advanceTimersByTime(1);
    expect(session.isAuthenticated()).toBe(false);
    expect(sessionStorage.getItem(STORAGE_KEY)).toBeNull();
    expect(navigate).toHaveBeenCalledWith(['/login'], { queryParams: { returnUrl: '/' } });
  });

  it('signs out without leaving a timer behind', () => {
    const navigateByUrl = vi.spyOn(TestBed.inject(Router), 'navigateByUrl').mockResolvedValue(true);
    const session = TestBed.inject(AuthSession);
    session.start(loginResult());

    session.signOut();
    vi.advanceTimersByTime(2 * ONE_HOUR);

    expect(session.isAuthenticated()).toBe(false);
    expect(sessionStorage.getItem(STORAGE_KEY)).toBeNull();
    expect(navigateByUrl).toHaveBeenCalledExactlyOnceWith('/login');
    expect(navigate).not.toHaveBeenCalled();
  });

  it('replaces the expiry timer when a new login arrives', () => {
    const session = TestBed.inject(AuthSession);
    session.start(loginResult('CUSTOMER', ONE_HOUR));
    session.start(loginResult('CUSTOMER', 2 * ONE_HOUR));

    vi.advanceTimersByTime(ONE_HOUR);

    expect(session.isAuthenticated()).toBe(true);
  });
});
