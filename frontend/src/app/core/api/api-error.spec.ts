import { HttpErrorResponse } from '@angular/common/http';
import { describe, expect, it } from 'vitest';
import { errorCodeOf } from './api-error';

// Cubre la extracción del código de error de la API de un error de HTTP, directo o envuelto en .cause
describe('errorCodeOf', () => {
  it('returns the code from the response body', () => {
    const error = new HttpErrorResponse({ status: 409, error: { code: 'EMAIL_ALREADY_REGISTERED' } });
    expect(errorCodeOf(error)).toBe('EMAIL_ALREADY_REGISTERED');
  });

  it('returns the code when the error is wrapped in a cause', () => {
    const error = { cause: new HttpErrorResponse({ status: 404, error: { code: 'PORTFOLIO_NOT_FOUND' } }) };
    expect(errorCodeOf(error)).toBe('PORTFOLIO_NOT_FOUND');
  });

  it('returns UNKNOWN when the response has no code', () => {
    const error = new HttpErrorResponse({ status: 0, error: new ProgressEvent('error') });
    expect(errorCodeOf(error)).toBe('UNKNOWN');
  });

  it('returns UNKNOWN for anything that is not an HTTP error', () => {
    expect(errorCodeOf(new Error('boom'))).toBe('UNKNOWN');
    expect(errorCodeOf(null)).toBe('UNKNOWN');
  });
});