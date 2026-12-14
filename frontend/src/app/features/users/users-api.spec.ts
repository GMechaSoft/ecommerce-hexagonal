import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { UsersApi } from './users-api';
import { page, user } from './users.page-testing';

describe('UsersApi', () => {
  let api: UsersApi;
  let backend: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    api = TestBed.inject(UsersApi);
    backend = TestBed.inject(HttpTestingController);
  });

  afterEach(() => backend.verify());

  it('lists one page of users', () => {
    let received: unknown;

    api.list({ page: 2, size: 50 }).subscribe((result) => (received = result));

    const request = backend.expectOne('/api/users?page=2&size=50');
    expect(request.request.method).toBe('GET');
    request.flush(page([user()]));
    expect(received).toEqual(page([user()]));
  });

  it('encodes the id so it stays one path segment', () => {
    api.get('../me').subscribe();

    backend.expectOne('/api/users/..%2Fme').flush(user());
  });

  it('creates a user with a role', () => {
    const body = {
      email: 'luis@example.com',
      fullName: 'Luis Gómez',
      password: 'secret-123',
      role: 'ADMIN' as const,
    };

    api.create(body).subscribe();

    const request = backend.expectOne('/api/users');
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual(body);
    request.flush(user({ role: 'ADMIN' }), { status: 201, statusText: 'Created' });
  });

  it('changes the status of a user', () => {
    api.changeStatus(user().id, false).subscribe();

    const request = backend.expectOne(`/api/users/${user().id}`);
    expect(request.request.method).toBe('PATCH');
    expect(request.request.body).toEqual({ enabled: false });
    request.flush(user({ enabled: false }));
  });
});
