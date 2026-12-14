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
