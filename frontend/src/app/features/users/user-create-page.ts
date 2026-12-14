import { ChangeDetectionStrategy, Component, DestroyRef, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { MatSnackBar } from '@angular/material/snack-bar';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { problemMessage, toProblemDetail } from '../../core/api/problem-detail';
import { Role, ROLES, USER_LIMITS } from '../../core/auth/auth.models';
import {
  fieldError,
  matchesPassword,
  notBlank,
  revalidateOnChange,
  showServerErrors,
} from '../../shared/forms';
import { UsersApi } from './users-api';
import { roleLabel } from './users.models';

/** An administrator creates an account with any role; it starts enabled. */
@Component({
  selector: 'app-user-create-page',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    MatButtonModule,
    MatCardModule,
    MatFormFieldModule,
    MatInputModule,
    MatSelectModule,
    ReactiveFormsModule,
    RouterLink,
  ],
  templateUrl: './user-create-page.html',
  styleUrl: './users.scss',
})
export class UserCreatePage {
  private readonly api = inject(UsersApi);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);
  private readonly snackBar = inject(MatSnackBar);
  private readonly destroyRef = inject(DestroyRef);

  private readonly fb = inject(NonNullableFormBuilder);
  protected readonly form = this.fb.group({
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
    // No default role: the administrator must choose one on purpose.
    role: this.fb.control<Role | null>(null, Validators.required),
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
  protected readonly roles = ROLES;
  protected readonly roleLabel = roleLabel;

  constructor() {
    revalidateOnChange(this.form.controls.password, this.form.controls.confirmPassword);
  }

  protected submit(): void {
    if (this.submitting()) {
      return;
    }
    const { fullName, email, role, password } = this.form.getRawValue();
    if (this.form.invalid || role === null) {
      this.form.markAllAsTouched();
      return;
    }
    this.submitting.set(true);
    this.errorMessage.set(null);
    this.api
      .create({ email: email.trim(), fullName: fullName.trim(), password, role })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (created) => {
          this.snackBar.open('Usuario creado.', 'OK', { duration: 4000 });
          void this.router.navigate(['..', created.id], { relativeTo: this.route });
        },
        error: (error: unknown) => this.showError(error),
      });
  }

  private showError(error: unknown): void {
    const problem = toProblemDetail(error);
    if (problem.status === 409) {
      showServerErrors(this.form, { email: 'Ya existe un usuario con este email.' });
      this.fail(null);
    } else if (showServerErrors(this.form, problem.fieldErrors)) {
      this.fail(null);
    } else {
      this.fail(problemMessage(problem));
    }
  }

  private fail(message: string | null): void {
    this.errorMessage.set(message);
    this.submitting.set(false);
  }
}
