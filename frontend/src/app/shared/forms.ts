import { AbstractControl, FormGroup, ValidationErrors, ValidatorFn } from '@angular/forms';

/** Like `@NotBlank` in the backend: `Validators.required` accepts a value of only spaces. */
export const notBlank: ValidatorFn = (control) =>
  typeof control.value === 'string' && control.value.trim() === '' ? { blank: true } : null;

/** The message to show under a field, for its first error; `null` when it has none. */
export function fieldError(control: AbstractControl): string | null {
  const errors: ValidationErrors | null = control.errors;
  if (errors === null) {
    return null;
  }
  if (typeof errors['server'] === 'string') {
    return errors['server'];
  }
  if (errors['required'] || errors['blank']) {
    return 'Este campo es obligatorio.';
  }
  if (errors['email']) {
    return 'Escribe un email válido.';
  }
  if (errors['minlength']) {
    return `Debe tener al menos ${errors['minlength'].requiredLength} caracteres.`;
  }
  if (errors['maxlength']) {
    return `Debe tener como máximo ${errors['maxlength'].requiredLength} caracteres.`;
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
