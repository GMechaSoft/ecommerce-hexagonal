import { LoginResult, Role } from './auth.models';

/** Test data: a login whose token expires `expiresInMs` after the current (possibly fake) time. */
export function loginResult(role: Role = 'CUSTOMER', expiresInMs = 60 * 60 * 1000): LoginResult {
  return {
    accessToken: 'token-123',
    tokenType: 'Bearer',
    expiresAt: new Date(Date.now() + expiresInMs).toISOString(),
    user: {
      id: '6f1c2b1e-8a4d-4f7e-9c3a-2d5b8e7f1a90',
      email: 'ana@example.com',
      fullName: 'Ana Pérez',
      role,
      enabled: true,
      createdAt: '2026-12-01T10:00:00Z',
    },
  };
}
