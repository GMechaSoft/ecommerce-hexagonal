import { DatePipe } from '@angular/common';
import {
  ChangeDetectionStrategy,
  Component,
  computed,
  DestroyRef,
  inject,
  signal,
} from '@angular/core';
import { rxResource, takeUntilDestroyed, toSignal } from '@angular/core/rxjs-interop';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatSnackBar } from '@angular/material/snack-bar';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { filter, map, of, switchMap, tap } from 'rxjs';
import { problemMessage, toProblemDetail } from '../../core/api/problem-detail';
import { AuthSession } from '../../core/auth/auth-session';
import { User } from '../../core/auth/auth.models';
import { injectConfirm } from '../../shared/confirm-dialog';
import { UsersApi } from './users-api';
import { roleLabel } from './users.models';

/** One user, with the only change the API allows: enabling or disabling the account. */
@Component({
  selector: 'app-user-detail-page',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [DatePipe, MatButtonModule, MatCardModule, MatProgressBarModule, RouterLink],
  templateUrl: './user-detail-page.html',
  styleUrl: './users.scss',
})
export class UserDetailPage {
  private readonly api = inject(UsersApi);
  private readonly session = inject(AuthSession);
  private readonly snackBar = inject(MatSnackBar);
  private readonly destroyRef = inject(DestroyRef);
  private readonly confirm = injectConfirm();

  private readonly userId = toSignal(
    inject(ActivatedRoute).paramMap.pipe(map((params) => params.get('id') ?? '')),
    { requireSync: true },
  );
  protected readonly user = rxResource({
    params: () => this.userId(),
    stream: ({ params }) => this.api.get(params),
  });
  /** The API refuses to let an administrator disable their own account. */
  protected readonly isCurrentUser = computed(
    () => this.user.hasValue() && this.user.value().id === this.session.currentUser()?.id,
  );
  protected readonly saving = signal(false);
  protected readonly errorMessage = signal<string | null>(null);
  protected readonly roleLabel = roleLabel;

  protected loadErrorMessage(error: unknown): string {
    const problem = toProblemDetail(error);
    // An id that is not a UUID is a 400; for the user, both mean the same.
    return problem.status === 404 || problem.status === 400
      ? 'No se encontró el usuario.'
      : problemMessage(problem);
  }

  protected toggleStatus(user: User): void {
    if (this.saving()) {
      return;
    }
    const enabled = !user.enabled;
    // Disabling locks the user out, so it asks first; enabling does not.
    const confirmed = enabled
      ? of(true)
      : this.confirm({
          title: 'Desactivar usuario',
          message: `${user.fullName} no podrá iniciar sesión hasta que se active de nuevo.`,
          confirmLabel: 'Desactivar',
        });
    confirmed
      .pipe(
        filter(Boolean),
        tap(() => {
          this.saving.set(true);
          this.errorMessage.set(null);
        }),
        switchMap(() => this.api.changeStatus(user.id, enabled)),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe({
        next: (updated) => {
          this.user.set(updated);
          this.saving.set(false);
          this.snackBar.open(updated.enabled ? 'Usuario activado.' : 'Usuario desactivado.', 'OK', {
            duration: 4000,
          });
        },
        error: (error: unknown) => {
          this.errorMessage.set(problemMessage(toProblemDetail(error)));
          this.saving.set(false);
        },
      });
  }
}
