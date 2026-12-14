import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { authInterceptor } from './auth.interceptor';
import { AuthSession } from './auth-session';
import { loginResult } from './auth.testing';
import { sessionExpiredInterceptor } from './session-expired.interceptor';

describe('HTTP interceptors', () => {
  let http: HttpClient;
  let backend: HttpTestingController;
  let session: AuthSession;

  beforeEach(() => {
    sessionStorage.clear();
    TestBed.configureTestingModule({
      providers: [
        provideRouter([]),
        provideHttpClient(withInterceptors([authInterceptor, sessionExpiredInterceptor])),
        provideHttpClientTesting(),
      ],
    });
    http = TestBed.inject(HttpClient);
    backend = TestBed.inject(HttpTestingController);
    session = TestBed.inject(AuthSession);
  });

  afterEach(() => backend.verify());

  describe('authInterceptor', () => {
    it('sends no token without a session', () => {
      http.get('/api/products').subscribe();

      expect(backend.expectOne('/api/products').request.headers.has('Authorization')).toBe(false);
    });

    it('sends the token to the API', () => {
      session.start(loginResult());

      http.get('/api/users/me').subscribe();

      expect(backend.expectOne('/api/users/me').request.headers.get('Authorization')).toBe(
        'Bearer token-123',
      );
    });

    it.each(['https://evil.example.com/api/products', '/apis/products', '/assets/data.json'])(
      'never sends the token to %s',
      (url) => {
        session.start(loginResult());

        http.get(url).subscribe();

        expect(backend.expectOne(url).request.headers.has('Authorization')).toBe(false);
      },
    );
  });

  describe('sessionExpiredInterceptor', () => {
    it('ends the session when the API rejects the token', () => {
      session.start(loginResult());
      const expire = vi.spyOn(session, 'expire').mockReturnValue();
      let status: number | null = null;

      http
        .get('/api/users/me')
        .subscribe({ error: (e: { status: number }) => (status = e.status) });
      backend.expectOne('/api/users/me').flush(null, { status: 401, statusText: 'Unauthorized' });

      expect(expire).toHaveBeenCalledOnce();
      expect(status).toBe(401);
    });

    it('leaves a 401 without a token to the caller, as on a failed login', () => {
      const expire = vi.spyOn(session, 'expire').mockReturnValue();
      let status: number | null = null;

      http
        .post('/api/auth/login', {})
        .subscribe({ error: (e: { status: number }) => (status = e.status) });
      backend.expectOne('/api/auth/login').flush(null, { status: 401, statusText: 'Unauthorized' });

      expect(expire).not.toHaveBeenCalled();
      expect(status).toBe(401);
    });

    it('keeps the session on other errors', () => {
      session.start(loginResult());

      http.get('/api/users').subscribe({ error: () => undefined });
      backend.expectOne('/api/users').flush(null, { status: 403, statusText: 'Forbidden' });

      expect(session.isAuthenticated()).toBe(true);
    });
  });
});
