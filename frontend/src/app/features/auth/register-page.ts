import { ChangeDetectionStrategy, Component, DestroyRef, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { catchError, EMPTY, switchMap } from 'rxjs';
import { problemMessage, toProblemDetail } from '../../core/api/problem-detail';
import { USER_LIMITS } from '../../core/auth/auth.models';
import {
  fieldError,
  matchesPassword,
  notBlank,
  revalidateOnChange,
  showServerErrors,
} from '../../shared/forms';
import { AuthApi } from './auth-api';
import { injectCompleteSignIn, SESSION_NOT_STARTED_MESSAGE } from './sign-in';

@Component({
  selector: 'app-register-page',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    MatButtonModule,
    MatCardModule,
    MatFormFieldModule,
    MatInputModule,
    ReactiveFormsModule,
    RouterLink,
  ],
  templateUrl: './register-page.html',
  styleUrl: './auth-page.scss',
})
export class RegisterPage {
  private readonly api = inject(AuthApi);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);
  private readonly destroyRef = inject(DestroyRef);
  private readonly completeSignIn = injectCompleteSignIn();

  protected readonly form = inject(NonNullableFormBuilder).group({
    fullName: [
      '',
      [Validators.required, notBlank, Validators.maxLength(USER_LIMITS.fullNameMaxLength)],
    ],
    email: [
      '',
      [
        Validators.required,
        notBlank,
        Validators.email,
        Validators.maxLength(USER_LIMITS.emailMaxLength),
      ],
    ],
    password: [
      '',
      [
        Validators.required,
        Validators.minLength(USER_LIMITS.passwordMinLength),
        Validators.maxLength(USER_LIMITS.passwordMaxLength),
      ],
    ],
    confirmPassword: ['', [Validators.required, matchesPassword]],
  });
  protected readonly submitting = signal(false);
  protected readonly errorMessage = signal<string | null>(null);
  protected readonly fieldError = fieldError;
  protected readonly limits = USER_LIMITS;

  constructor() {
    revalidateOnChange(this.form.controls.password, this.form.controls.confirmPassword);
  }

  protected submit(): void {
    if (this.submitting()) {
      return;
    }
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const { fullName, email, password } = this.form.getRawValue();
    const credentials = { email: email.trim(), password };
    this.submitting.set(true);
    this.errorMessage.set(null);
    this.api
      .register({ ...credentials, fullName: fullName.trim() })
      .pipe(
        switchMap(() =>
          this.api.login(credentials).pipe(
            // The account exists already; only the automatic sign-in failed.
            catchError(() => {
              this.goToLogin();
              return EMPTY;
            }),
          ),
        ),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe({
        next: (login) => {
          if (!this.completeSignIn(login)) {
            this.fail(SESSION_NOT_STARTED_MESSAGE);
          }
        },
        error: (error: unknown) => this.showRegisterError(error),
      });
  }

  private showRegisterError(error: unknown): void {
    const problem = toProblemDetail(error);
    if (problem.status === 409) {
      showServerErrors(this.form, { email: 'Ya existe una cuenta con este email.' });
      this.fail(null);
    } else if (showServerErrors(this.form, problem.fieldErrors)) {
      this.fail(null);
    } else {
      this.fail(problemMessage(problem));
    }
  }

  private goToLogin(): void {
    const returnUrl = this.route.snapshot.queryParamMap.get('returnUrl');
    void this.router.navigate(['/login'], {
      queryParams: returnUrl === null ? { registered: true } : { registered: true, returnUrl },
    });
  }

  private fail(message: string | null): void {
    this.errorMessage.set(message);
    this.submitting.set(false);
  }
}
