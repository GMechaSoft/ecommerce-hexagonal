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

function loginRedirect(): UrlTree {
  const router = inject(Router);
  // During canMatch the target URL is only known from the navigation in progress.
  const returnUrl = router.currentNavigation()?.extractedUrl.toString();
  return router.createUrlTree(['/login'], {
    queryParams: returnUrl === undefined ? {} : { returnUrl },
  });
}
