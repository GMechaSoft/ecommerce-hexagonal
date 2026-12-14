import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { API_BASE_URL, isApiUrl } from '../api/api-base-url';
import { AuthSession } from './auth-session';

/**
 * Sends the session token to our API, and only there: a request to any other origin must not
 * carry it.
 */
export const authInterceptor: HttpInterceptorFn = (request, next) => {
  const token = inject(AuthSession).accessToken();
  if (token === null || !isApiUrl(request.url, inject(API_BASE_URL))) {
    return next(request);
  }
  return next(request.clone({ setHeaders: { Authorization: `Bearer ${token}` } }));
};
