import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { loginResult } from '../../core/auth/auth.testing';
import { AuthApi } from './auth-api';

describe('AuthApi', () => {
  let api: AuthApi;
  let backend: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    api = TestBed.inject(AuthApi);
    backend = TestBed.inject(HttpTestingController);
  });

  afterEach(() => backend.verify());

  it('logs in with the credentials', () => {
    const result = loginResult();
    let received: unknown;

    api
      .login({ email: 'ana@example.com', password: 'secret-123' })
      .subscribe((r) => (received = r));

    const request = backend.expectOne('/api/auth/login');
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual({ email: 'ana@example.com', password: 'secret-123' });
    request.flush(result);
    expect(received).toEqual(result);
  });

  it('registers a customer', () => {
    const body = { email: 'ana@example.com', fullName: 'Ana Pérez', password: 'secret-123' };

    api.register(body).subscribe();

    const request = backend.expectOne('/api/auth/register');
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual(body);
    request.flush(loginResult().user, { status: 201, statusText: 'Created' });
  });
});
