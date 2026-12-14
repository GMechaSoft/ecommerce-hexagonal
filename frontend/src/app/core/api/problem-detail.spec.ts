import { HttpErrorResponse } from '@angular/common/http';
import { problemMessage, toProblemDetail } from './problem-detail';

function httpError(status: number, error: unknown): HttpErrorResponse {
  return new HttpErrorResponse({ status, error });
}

describe('toProblemDetail', () => {
  it('reads a problem+json body with field errors', () => {
    const problem = toProblemDetail(
      httpError(400, {
        type: 'about:blank',
        title: 'Bad Request',
        status: 400,
        detail: 'The request has invalid fields',
        errors: { email: 'must be a well-formed email address', password: 42 },
      }),
    );

    expect(problem).toEqual({
      status: 400,
      title: 'Bad Request',
      detail: 'The request has invalid fields',
      fieldErrors: { email: 'must be a well-formed email address' },
    });
  });

  it('uses null for the fields the backend leaves out', () => {
    expect(toProblemDetail(httpError(404, { status: 404 }))).toEqual({
      status: 404,
      title: null,
      detail: null,
      fieldErrors: {},
    });
  });

  it.each([
    ['a text body', 'Bad Gateway'],
    ['no body', null],
    ['an array', ['x']],
  ])('keeps only the status when the body is %s', (_case, body) => {
    expect(toProblemDetail(httpError(502, body))).toEqual({
      status: 502,
      title: null,
      detail: null,
      fieldErrors: {},
    });
  });

  it('reads an HTTP error wrapped as the cause of another error', () => {
    const wrapped = new Error('Resource failed', { cause: httpError(404, { status: 404 }) });

    expect(toProblemDetail(wrapped).status).toBe(404);
  });

  it('treats anything that is not an HTTP error as a failed connection', () => {
    expect(toProblemDetail(new Error('boom')).status).toBe(0);
  });
});

describe('problemMessage', () => {
  const problem = (status: number, detail: string | null = null) => ({
    status,
    title: null,
    detail,
    fieldErrors: {},
  });

  it.each([400, 409, 422])('shows the backend detail for a %i', (status) => {
    expect(problemMessage(problem(status, 'Insufficient stock'))).toBe('Insufficient stock');
  });

  it('falls back to a fixed message when a 422 has no detail', () => {
    expect(problemMessage(problem(422))).toBe('La solicitud no es válida.');
  });

  it('hides the detail of an unexpected error', () => {
    expect(problemMessage(problem(500, 'NullPointerException at line 3'))).toBe(
      'Ocurrió un error inesperado. Inténtalo más tarde.',
    );
  });

  it('explains a failed connection', () => {
    expect(problemMessage(problem(0))).toContain('No se pudo conectar');
  });
});
