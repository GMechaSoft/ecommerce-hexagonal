/** Body of `POST /api/auth/login` (`LoginRequest` in the backend). */
export interface LoginRequest {
  email: string;
  password: string;
}

/** Body of `POST /api/auth/register` (`RegisterRequest` in the backend). */
export interface RegisterRequest {
  email: string;
  fullName: string;
  password: string;
}

/** Limits of the backend request DTOs, repeated so the forms warn before sending. */
export const AUTH_LIMITS = {
  emailMaxLength: 254,
  fullNameMaxLength: 150,
  loginPasswordMaxLength: 128,
  passwordMinLength: 8,
  passwordMaxLength: 72,
} as const;
