import { HttpErrorResponse, HttpInterceptorFn, HttpStatusCode } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, throwError } from 'rxjs';
import { AuthSession } from './auth-session';

/** `HttpErrorResponse.status` is a plain number, so the enum is compared as one. */
const UNAUTHORIZED: number = HttpStatusCode.Unauthorized;

/**
 * A 401 on a request that carried the token means the API no longer accepts it (expired,
 * or signed with another key): the session ends. A 401 without a token, such as wrong
 * credentials on the login form, is left to the page that made the request. Either way the
 * error goes on to the caller.
 */
export const sessionExpiredInterceptor: HttpInterceptorFn = (request, next) => {
  const session = inject(AuthSession);
  return next(request).pipe(
    catchError((error: unknown) => {
      if (
        error instanceof HttpErrorResponse &&
        error.status === UNAUTHORIZED &&
        request.headers.has('Authorization')
      ) {
        session.expire();
      }
      return throwError(() => error);
    }),
  );
};
