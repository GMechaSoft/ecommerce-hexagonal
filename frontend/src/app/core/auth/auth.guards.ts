import { inject } from '@angular/core';
import { CanMatchFn, Router, UrlTree } from '@angular/router';
import { AuthSession } from './auth-session';
import { Role } from './auth.models';

/**
 * Route guards. They only spare the user screens they cannot use: the API checks the session
 * and the role again on every request.
 */

/** Requires a session; without one, goes to the login page and back here afterwards. */
export const authGuard: CanMatchFn = () => inject(AuthSession).isAuthenticated() || loginRedirect();

/** Requires a session with the given role; any other user goes to the home page. */
export function roleGuard(role: Role): CanMatchFn {
  return () => {
    const session = inject(AuthSession);
    if (!session.isAuthenticated()) {
      return loginRedirect();
    }
    return session.role() === role || inject(Router).createUrlTree(['/']);
  };
}

/** For the login and sign-up pages: a signed-in user goes to the home page instead. */
export const guestGuard: CanMatchFn = () =>
  !inject(AuthSession).isAuthenticated() || inject(Router).createUrlTree(['/']);

/**
 * The page to open after signing in. `returnUrl` comes from the address bar, so anyone can
 * craft it: only a path inside this app is accepted (`//host` and `/\host` are read by browsers
 * as another site), and never the login or sign-up pages, which would loop.
 */
export function safeReturnUrl(returnUrl: string | null): string {
  if (
    returnUrl === null ||
    !returnUrl.startsWith('/') ||
    returnUrl.startsWith('//') ||
    returnUrl.startsWith('/\\') ||
    /^\/(login|register)(?=[/?#]|$)/.test(returnUrl)
  ) {
    return '/';
  }
  return returnUrl;
}

function loginRedirect(): UrlTree {
  const router = inject(Router);
  // During canMatch the target URL is only known from the navigation in progress.
  const returnUrl = router.currentNavigation()?.extractedUrl.toString();
  return router.createUrlTree(['/login'], {
    queryParams: returnUrl === undefined ? {} : { returnUrl },
  });
}
