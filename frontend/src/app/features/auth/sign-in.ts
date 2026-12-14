import { inject } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { AuthSession } from '../../core/auth/auth-session';
import { safeReturnUrl } from '../../core/auth/auth.guards';
import { LoginResult } from '../../core/auth/auth.models';

/**
 * Returns the last step of both pages: open the session and go back where the user was
 * (`returnUrl`), or home. The function returns `false` when the session could not be opened.
 * Call it while the page is being created, because it uses `inject`.
 */
export function injectCompleteSignIn(): (login: LoginResult) => boolean {
  const session = inject(AuthSession);
  const router = inject(Router);
  const route = inject(ActivatedRoute);
  return (login) => {
    if (!session.start(login)) {
      return false;
    }
    void router.navigateByUrl(safeReturnUrl(route.snapshot.queryParamMap.get('returnUrl')));
    return true;
  };
}

/** Shown when the API accepted the credentials but the session could not be opened. */
export const SESSION_NOT_STARTED_MESSAGE =
  'No se pudo abrir la sesión. Comprueba la fecha y la hora del dispositivo.';
