import { ChangeDetectionStrategy, Component, DestroyRef, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { problemMessage, toProblemDetail } from '../../core/api/problem-detail';
import { USER_LIMITS } from '../../core/auth/auth.models';
import { fieldError, notBlank, showServerErrors } from '../../shared/forms';
import { AuthApi } from './auth-api';
import { injectCompleteSignIn, SESSION_NOT_STARTED_MESSAGE } from './sign-in';

@Component({
  selector: 'app-login-page',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    MatButtonModule,
    MatCardModule,
    MatFormFieldModule,
    MatInputModule,
    ReactiveFormsModule,
    RouterLink,
  ],
  templateUrl: './login-page.html',
  styleUrl: './auth-page.scss',
})
export class LoginPage {
  private readonly api = inject(AuthApi);
  private readonly destroyRef = inject(DestroyRef);
  private readonly completeSignIn = injectCompleteSignIn();

  protected readonly form = inject(NonNullableFormBuilder).group({
    email: [
      '',
      [
        Validators.required,
        notBlank,
        Validators.email,
        Validators.maxLength(USER_LIMITS.emailMaxLength),
      ],
    ],
    password: ['', [Validators.required, Validators.maxLength(USER_LIMITS.loginPasswordMaxLength)]],
  });
  protected readonly submitting = signal(false);
  protected readonly errorMessage = signal<string | null>(null);
  /** Set when the sign-up page sends the user here after creating the account. */
  protected readonly justRegistered =
    inject(ActivatedRoute).snapshot.queryParamMap.get('registered') === 'true';
  protected readonly fieldError = fieldError;

  protected submit(): void {
    if (this.submitting()) {
      return;
    }
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const { email, password } = this.form.getRawValue();
    this.submitting.set(true);
    this.errorMessage.set(null);
    this.api
      .login({ email: email.trim(), password })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (login) => {
          if (!this.completeSignIn(login)) {
            this.fail(SESSION_NOT_STARTED_MESSAGE);
          }
        },
        error: (error: unknown) => {
          const problem = toProblemDetail(error);
          if (problem.status === 401) {
            this.fail('El email o la contraseña no son correctos.');
          } else if (showServerErrors(this.form, problem.fieldErrors)) {
            this.fail(null);
          } else {
            this.fail(problemMessage(problem));
          }
        },
      });
  }

  private fail(message: string | null): void {
    this.errorMessage.set(message);
    this.submitting.set(false);
  }
}
