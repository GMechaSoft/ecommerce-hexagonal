import { FormControl, FormGroup, Validators } from '@angular/forms';
import {
  amount,
  fieldError,
  matchesPassword,
  notBlank,
  positiveAmount,
  showServerErrors,
  textOrNull,
  wholeNumber,
} from './forms';

describe('notBlank', () => {
  it.each(['', '   '])('rejects %j', (value) => {
    expect(notBlank(new FormControl(value))).toEqual({ blank: true });
  });

  it('accepts text', () => {
    expect(notBlank(new FormControl(' Ana '))).toBeNull();
  });
});

describe('amount', () => {
  it.each(['', '12', '12.5', '12.50', '9999999999.99'])('accepts %j', (value) => {
    expect(amount(new FormControl(value))).toBeNull();
  });

  it.each(['-1', '1.234', '1,50', '1e3', 'abc', '10000000000'])('rejects %j', (value) => {
    expect(amount(new FormControl(value))).toEqual({ amount: true });
  });
});

describe('positiveAmount', () => {
  it('rejects zero', () => {
    expect(positiveAmount(new FormControl('0.00'))).toEqual({ notPositive: true });
  });

  it('accepts a positive amount', () => {
    expect(positiveAmount(new FormControl('0.01'))).toBeNull();
  });
});

describe('wholeNumber', () => {
  it.each(['0', '25'])('accepts %j', (value) => {
    expect(wholeNumber(new FormControl(value))).toBeNull();
  });

  it.each(['-1', '1.5', 'x'])('rejects %j', (value) => {
    expect(wholeNumber(new FormControl(value))).toEqual({ wholeNumber: true });
  });
});

describe('textOrNull', () => {
  it('sends a blank optional field as null', () => {
    expect(textOrNull('   ')).toBeNull();
  });

  it('trims the text', () => {
    expect(textOrNull(' Cable USB ')).toBe('Cable USB');
  });
});

describe('matchesPassword', () => {
  function form(password: string, confirmation: string): FormGroup {
    const group = new FormGroup({
      password: new FormControl(password),
      confirmPassword: new FormControl(confirmation, matchesPassword),
    });
    // The validator reads its sibling, which exists only once the group is built.
    group.controls.confirmPassword.updateValueAndValidity();
    return group;
  }

  it('accepts the same password', () => {
    expect(form('secret-123', 'secret-123').controls['confirmPassword'].errors).toBeNull();
  });

  it('rejects a different password', () => {
    expect(form('secret-123', 'secret-124').controls['confirmPassword'].errors).toEqual({
      passwordMismatch: true,
    });
    expect(fieldError(form('a', 'b').controls['confirmPassword'])).toBe(
      'Las contraseñas no coinciden.',
    );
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
    [control('0', Validators.min(1)), 'Debe ser como mínimo 1.'],
    [control('12', Validators.max(10)), 'Debe ser como máximo 10.'],
    [control('0', positiveAmount), 'Debe ser mayor que 0.'],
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
