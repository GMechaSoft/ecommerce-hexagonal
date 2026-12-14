import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { AbstractControl, FormGroup, ValidationErrors, ValidatorFn } from '@angular/forms';

/** Like `@NotBlank` in the backend: `Validators.required` accepts a value of only spaces. */
export const notBlank: ValidatorFn = (control) =>
  typeof control.value === 'string' && control.value.trim() === '' ? { blank: true } : null;

/** An amount of money as the backend accepts it: up to ten digits and two decimals. */
export const AMOUNT_PATTERN = /^\d{1,10}(\.\d{1,2})?$/;

/** Like `Money` in the backend: `12`, `12.5` or `12.50`; an empty field is left to `required`. */
export const amount: ValidatorFn = (control) =>
  isEmpty(control.value) || AMOUNT_PATTERN.test(String(control.value).trim())
    ? null
    : { amount: true };

/** For prices: the amount must be greater than zero. Use it together with `amount`. */
export const positiveAmount: ValidatorFn = (control) =>
  isEmpty(control.value) || Number(control.value) > 0 ? null : { notPositive: true };

/** A whole number without sign or decimals, such as a quantity. */
export const wholeNumber: ValidatorFn = (control) =>
  isEmpty(control.value) || /^\d+$/.test(String(control.value).trim())
    ? null
    : { wholeNumber: true };

/** Turns the text of an optional field into the value to send: `null` when it is blank. */
export function textOrNull(value: string | null): string | null {
  const trimmed = value?.trim() ?? '';
  return trimmed === '' ? null : trimmed;
}

/** What Angular's `min`, `max`, `minlength` and `maxlength` validators report. */
interface LimitErrors {
  min?: { min: number };
  max?: { max: number };
  minlength?: { requiredLength: number };
  maxlength?: { requiredLength: number };
}

function isEmpty(value: unknown): boolean {
  return (
    value === null || value === undefined || (typeof value === 'string' && value.trim() === '')
  );
}

/** On a confirmation field: it must repeat the `password` field of the same form. */
export const matchesPassword: ValidatorFn = (control) => {
  const password: unknown = control.parent?.get('password')?.value;
  return password === undefined || control.value === password ? null : { passwordMismatch: true };
};

/**
 * Checks `confirmation` again whenever `password` changes, since a validator only runs when its
 * own control changes. Call it while the component is created: it stops with the component.
 */
export function revalidateOnChange(password: AbstractControl, confirmation: AbstractControl): void {
  password.valueChanges
    .pipe(takeUntilDestroyed())
    .subscribe(() => confirmation.updateValueAndValidity());
}

/** The message to show under a field, for its first error; `null` when it has none. */
export function fieldError(control: AbstractControl): string | null {
  const errors: ValidationErrors | null = control.errors;
  if (errors === null) {
    return null;
  }
  const { min, max, minlength, maxlength } = errors as LimitErrors;
  if (typeof errors['server'] === 'string') {
    return errors['server'];
  }
  if (errors['required'] || errors['blank']) {
    return 'Este campo es obligatorio.';
  }
  if (errors['passwordMismatch']) {
    return 'Las contraseñas no coinciden.';
  }
  if (errors['amount']) {
    return 'Escribe un importe con hasta dos decimales, con punto y sin separador de miles.';
  }
  if (errors['notPositive']) {
    return 'Debe ser mayor que 0.';
  }
  if (errors['wholeNumber']) {
    return 'Escribe un número entero, sin decimales.';
  }
  if (min !== undefined) {
    return `Debe ser como mínimo ${min.min}.`;
  }
  if (max !== undefined) {
    return `Debe ser como máximo ${max.max}.`;
  }
  if (errors['email']) {
    return 'Escribe un email válido.';
  }
  if (minlength !== undefined) {
    return `Debe tener al menos ${minlength.requiredLength} caracteres.`;
  }
  if (maxlength !== undefined) {
    return `Debe tener como máximo ${maxlength.requiredLength} caracteres.`;
  }
  return 'El valor no es válido.';
}

/**
 * Shows the field errors of a rejected request next to their fields. The error goes away as
 * soon as the user edits the field, because the validators then run again. Returns whether
 * any field of the form was marked, so the caller can fall back to a general message.
 */
export function showServerErrors(
  form: FormGroup,
  fieldErrors: Readonly<Record<string, string>>,
): boolean {
  let marked = false;
  for (const [field, message] of Object.entries(fieldErrors)) {
    const control = form.get(field);
    if (control !== null) {
      control.setErrors({ ...control.errors, server: message });
      control.markAsTouched();
      marked = true;
    }
  }
  return marked;
}
