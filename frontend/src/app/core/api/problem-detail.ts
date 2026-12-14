import { HttpErrorResponse } from '@angular/common/http';
import { isRecord } from '../../shared/type-guards';

/**
 * An API error (RFC 9457), normalized: every field is present and an absent value is `null`
 * (ADR 0006). `status` is `0` when the request never got an answer (network down, proxy
 * unreachable).
 */
export interface ProblemDetail {
  status: number;
  title: string | null;
  detail: string | null;
  /** Field name to message, from a failed `@Valid`; empty for any other error. */
  fieldErrors: Readonly<Record<string, string>>;
}

/**
 * Turns any error from `HttpClient` into a `ProblemDetail`, whatever its body. It also accepts
 * an error that carries the HTTP one as its `cause`, as a resource (`rxResource`) may wrap it.
 */
export function toProblemDetail(failure: unknown): ProblemDetail {
  const error = failure instanceof Error && failure.cause !== undefined ? failure.cause : failure;
  if (!(error instanceof HttpErrorResponse)) {
    return { status: 0, title: null, detail: null, fieldErrors: {} };
  }
  const body: unknown = error.error;
  if (!isRecord(body)) {
    return { status: error.status, title: null, detail: null, fieldErrors: {} };
  }
  return {
    status: error.status,
    title: stringOrNull(body['title']),
    detail: stringOrNull(body['detail']),
    fieldErrors: fieldErrorsOf(body['errors']),
  };
}

/**
 * A message for the user. The backend writes its details in English, so only the errors whose
 * detail is specific to the request (rejected data, business rules, conflicts) show it; the
 * rest get a fixed message.
 */
export function problemMessage(problem: ProblemDetail): string {
  switch (problem.status) {
    case 0:
      return 'No se pudo conectar con el servidor. Inténtalo de nuevo.';
    case 400:
    case 409:
    case 422:
      return problem.detail ?? 'La solicitud no es válida.';
    case 401:
      return 'Debes iniciar sesión.';
    case 403:
      return 'No tienes permiso para hacer esto.';
    case 404:
      return 'No se encontró lo que buscas.';
    default:
      return 'Ocurrió un error inesperado. Inténtalo más tarde.';
  }
}

function stringOrNull(value: unknown): string | null {
  return typeof value === 'string' && value.trim() !== '' ? value : null;
}

function fieldErrorsOf(value: unknown): Record<string, string> {
  if (!isRecord(value)) {
    return {};
  }
  const errors: Record<string, string> = {};
  for (const [field, message] of Object.entries(value)) {
    if (typeof message === 'string') {
      errors[field] = message;
    }
  }
  return errors;
}
