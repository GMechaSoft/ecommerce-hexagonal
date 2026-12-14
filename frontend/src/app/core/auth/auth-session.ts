import { computed, DestroyRef, inject, Injectable, InjectionToken, signal } from '@angular/core';
import { Router } from '@angular/router';
import { LoginResult, Role, ROLES, User } from './auth.models';
import { isRecord } from '../../shared/type-guards';

/** Where the session survives a page reload; it is cleared when the tab closes (ADR 0010). */
export const SESSION_STORAGE = new InjectionToken<Storage>('SESSION_STORAGE', {
  providedIn: 'root',
  factory: () => sessionStorage,
});

const STORAGE_KEY = 'ecommerce.session';

/** `setTimeout` treats longer delays as 0 and would fire at once. */
const MAX_TIMER_DELAY_MS = 2_147_483_647;

interface StoredSession {
  accessToken: string;
  expiresAt: string;
  user: User;
}

/**
 * The signed-in user and their token. It is the only state shared by every feature. The
 * session ends on sign-out, when `expiresAt` arrives (there is no refresh token) or when the
 * API rejects the token.
 */
@Injectable({ providedIn: 'root' })
export class AuthSession {
  private readonly storage = inject(SESSION_STORAGE);
  private readonly router = inject(Router);
  private readonly session = signal<StoredSession | null>(null);
  private expiryTimer: ReturnType<typeof setTimeout> | null = null;

  readonly currentUser = computed<User | null>(() => this.session()?.user ?? null);
  readonly isAuthenticated = computed(() => this.session() !== null);
  readonly role = computed<Role | null>(() => this.session()?.user.role ?? null);
  readonly accessToken = computed<string | null>(() => this.session()?.accessToken ?? null);

  constructor() {
    inject(DestroyRef).onDestroy(() => this.clearTimer());
    this.restore();
  }

  /**
   * Opens the session from a successful login. Returns `false`, and stays signed out, when the
   * result cannot be used: for instance a token already past `expiresAt` because the device
   * clock is wrong.
   */
  start(login: LoginResult): boolean {
    const session: StoredSession = {
      accessToken: login.accessToken,
      expiresAt: login.expiresAt,
      user: login.user,
    };
    if (!isValidSession(session)) {
      this.clear();
      return false;
    }
    this.storage.setItem(STORAGE_KEY, JSON.stringify(session));
    this.activate(session);
    return true;
  }

  /** The user chose to leave. */
  signOut(): void {
    this.clear();
    void this.router.navigateByUrl('/login');
  }

  /**
   * The token is no longer valid. Back on the login page, the user returns where they were.
   */
  expire(): void {
    const returnUrl = this.router.url;
    this.clear();
    const queryParams = returnUrl.startsWith('/login') ? {} : { returnUrl };
    void this.router.navigate(['/login'], { queryParams });
  }

  private restore(): void {
    const session = readStoredSession(this.storage);
    if (session === null) {
      this.storage.removeItem(STORAGE_KEY);
      return;
    }
    this.activate(session);
  }

  private activate(session: StoredSession): void {
    this.clearTimer();
    this.session.set(session);
    const delay = Math.min(Date.parse(session.expiresAt) - Date.now(), MAX_TIMER_DELAY_MS);
    this.expiryTimer = setTimeout(() => this.expire(), delay);
  }

  private clear(): void {
    this.clearTimer();
    this.session.set(null);
    this.storage.removeItem(STORAGE_KEY);
  }

  private clearTimer(): void {
    if (this.expiryTimer !== null) {
      clearTimeout(this.expiryTimer);
      this.expiryTimer = null;
    }
  }
}

/** Anything in storage may be stale or edited by hand, so it is checked before use. */
function readStoredSession(storage: Storage): StoredSession | null {
  const raw = storage.getItem(STORAGE_KEY);
  if (raw === null) {
    return null;
  }
  try {
    const parsed: unknown = JSON.parse(raw);
    return isValidSession(parsed) ? parsed : null;
  } catch {
    return null;
  }
}

function isValidSession(value: unknown): value is StoredSession {
  if (!isRecord(value) || !isRecord(value['user'])) {
    return false;
  }
  const { accessToken, expiresAt, user } = value;
  return (
    typeof accessToken === 'string' &&
    accessToken !== '' &&
    typeof expiresAt === 'string' &&
    Date.parse(expiresAt) > Date.now() &&
    typeof user['id'] === 'string' &&
    ROLES.includes(user['role'] as Role)
  );
}
