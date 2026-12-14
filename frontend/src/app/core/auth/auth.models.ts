/**
 * Types of the identity API that the session needs. They live in `core` because the session
 * does, and the features that show users import them from here.
 */

export const ROLES = ['ADMIN', 'CUSTOMER'] as const;

export type Role = (typeof ROLES)[number];

/** `UserResult` from the backend. */
export interface User {
  id: string;
  email: string;
  fullName: string;
  role: Role;
  enabled: boolean;
  /** ISO-8601 instant. */
  createdAt: string;
}

/** `LoginResult` from the backend. */
export interface LoginResult {
  accessToken: string;
  tokenType: string;
  /** ISO-8601 instant at which the token stops being accepted. */
  expiresAt: string;
  user: User;
}

/**
 * Limits of the backend request DTOs for user fields (`LoginRequest`, `RegisterRequest`,
 * `CreateUserRequest`), repeated so the forms warn before sending.
 */
export const USER_LIMITS = {
  emailMaxLength: 254,
  fullNameMaxLength: 150,
  loginPasswordMaxLength: 128,
  passwordMinLength: 8,
  /**
   * BCrypt's limit is 72 bytes, and this counts characters: a long password with accents or
   * `ñ` (2 bytes each in UTF-8) passes here and the API rejects it with a 400 on the field.
   * Accepted as a rare case; counting bytes with `TextEncoder` would close the gap.
   */
  passwordMaxLength: 72,
} as const;
