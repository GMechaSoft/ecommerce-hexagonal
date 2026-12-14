import { FormControl, FormGroup, Validators } from '@angular/forms';
import { fieldError, notBlank, showServerErrors } from './forms';

describe('notBlank', () => {
  it.each(['', '   '])('rejects %j', (value) => {
    expect(notBlank(new FormControl(value))).toEqual({ blank: true });
  });

  it('accepts text', () => {
    expect(notBlank(new FormControl(' Ana '))).toBeNull();
  });
});

describe('fieldError', () => {
  const control = (value: string, ...validators: Parameters<typeof Validators.compose>[0]) =>
    new FormControl(value, Validators.compose(validators));

  it('is null for a valid field', () => {
    expect(fieldError(control('ana@example.com', Validators.email))).toBeNull();
  });

  it.each([
    [control('', Validators.required), 'Este campo es obligatorio.'],
    [control('  ', notBlank), 'Este campo es obligatorio.'],
    [control('ana', Validators.email), 'Escribe un email válido.'],
    [control('abc', Validators.minLength(8)), 'Debe tener al menos 8 caracteres.'],
    [control('abcdef', Validators.maxLength(5)), 'Debe tener como máximo 5 caracteres.'],
  ])('explains the error of %#', (field, message) => {
    expect(fieldError(field)).toBe(message);
  });
});

describe('showServerErrors', () => {
  function form(): FormGroup<{ email: FormControl<string> }> {
    return new FormGroup({
      email: new FormControl('ana@example.com', {
        nonNullable: true,
        validators: Validators.email,
      }),
    });
  }

  it('marks the fields named by the server and shows their message', () => {
    const group = form();

    expect(showServerErrors(group, { email: 'must be unique' })).toBe(true);

    expect(group.controls.email.touched).toBe(true);
    expect(fieldError(group.controls.email)).toBe('must be unique');
  });

  it('forgets the server error once the user edits the field', () => {
    const group = form();
    showServerErrors(group, { email: 'must be unique' });

    group.controls.email.setValue('otra@example.com');

    expect(group.controls.email.valid).toBe(true);
  });

  it('reports when no field of the form was named', () => {
    expect(showServerErrors(form(), { unknownField: 'bad' })).toBe(false);
    expect(showServerErrors(form(), {})).toBe(false);
  });
});
