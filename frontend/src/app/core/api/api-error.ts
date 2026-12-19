import { HttpErrorResponse } from '@angular/common/http';
import { ApiError } from './api.models';

// Devuelve el código de error de la API de un error de HTTP (también si viene en .cause, como en rxResource); UNKNOWN si no lo hay
export function errorCodeOf(error: unknown): string {
  const cause = (error as { cause?: unknown } | null)?.cause ?? error;
  if (cause instanceof HttpErrorResponse) {
    const body = cause.error as Partial<ApiError> | null;
    if (typeof body?.code === 'string') {
      return body.code;
    }
  }
  return 'UNKNOWN';
}